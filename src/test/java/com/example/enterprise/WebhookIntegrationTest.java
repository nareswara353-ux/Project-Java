package com.example.enterprise;

import com.example.enterprise.infrastructure.webhook.HmacSigner;
import com.example.enterprise.infrastructure.webhook.JpaWebhookRepository;
import com.example.enterprise.infrastructure.webhook.WebhookEntity;
import com.example.enterprise.interfaces.rest.dto.AuthResponse;
import com.example.enterprise.interfaces.rest.dto.LoginRequest;
import com.example.enterprise.interfaces.rest.dto.ProductRequest;
import com.example.enterprise.interfaces.rest.dto.ProductResponse;
import com.example.enterprise.interfaces.rest.dto.WebhookCreateRequest;
import com.example.enterprise.interfaces.rest.dto.WebhookResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class WebhookIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private JpaWebhookRepository webhookRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private static WireMockServer wireMock;
    private String token;

    @BeforeAll
    void setUp() {
        wireMock = new WireMockServer(WireMockConfiguration.options().dynamicPort());
        wireMock.start();

        ResponseEntity<AuthResponse> res = restTemplate.postForEntity(
                "/api/auth/login",
                new LoginRequest("admin", "admin123"),
                AuthResponse.class);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        token = Objects.requireNonNull(res.getBody()).accessToken();
    }

    @AfterAll
    void tearDown() {
        if (wireMock != null) {
            wireMock.stop();
        }
    }

    private HttpHeaders authHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(token);
        return headers;
    }

    @Test
    void register_shouldReturn201WithWebhook() {
        WebhookCreateRequest request = new WebhookCreateRequest(
                "http://localhost:1234/hook",
                "test-secret-1234567890",
                "ProductCreated",
                "test webhook"
        );

        ResponseEntity<WebhookResponse> res = restTemplate.exchange(
                "/api/webhooks",
                HttpMethod.POST,
                new HttpEntity<>(request, authHeaders()),
                WebhookResponse.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(res.getBody()).isNotNull();
        assertThat(res.getBody().url()).isEqualTo("http://localhost:1234/hook");
        assertThat(res.getBody().active()).isTrue();
    }

    @Test
    void register_withInvalidUrl_shouldReturn400() {
        WebhookCreateRequest request = new WebhookCreateRequest(
                "not-a-url",
                "test-secret-1234567890",
                "*",
                null
        );

        ResponseEntity<String> res = restTemplate.exchange(
                "/api/webhooks",
                HttpMethod.POST,
                new HttpEntity<>(request, authHeaders()),
                String.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void register_withShortSecret_shouldReturn400() {
        WebhookCreateRequest request = new WebhookCreateRequest(
                "http://localhost:1234/hook",
                "short",
                "*",
                null
        );

        ResponseEntity<String> res = restTemplate.exchange(
                "/api/webhooks",
                HttpMethod.POST,
                new HttpEntity<>(request, authHeaders()),
                String.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void list_shouldReturnRegisteredWebhooks() {
        ResponseEntity<List<WebhookResponse>> res = restTemplate.exchange(
                "/api/webhooks",
                HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                new org.springframework.core.ParameterizedTypeReference<>() {});

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(res.getBody()).isNotNull();
    }

    @Test
    void productEvent_shouldTriggerWebhookDelivery() throws Exception {
        String secret = "test-secret-for-delivery-" + UUID.randomUUID();
        WebhookEntity webhook = WebhookEntity.builder()
                .id(UUID.randomUUID())
                .url("http://localhost:" + wireMock.port() + "/hook")
                .secret(secret)
                .events("*")
                .active(true)
                .createdAt(java.time.Instant.now())
                .build();
        webhookRepository.save(webhook);

        wireMock.stubFor(post(urlEqualTo("/hook"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"ok\":true}")));

        restTemplate.exchange(
                "/api/products",
                HttpMethod.POST,
                new HttpEntity<>(new ProductRequest("Webhook-Test-" + UUID.randomUUID(), 99.0, 1), authHeaders()),
                ProductResponse.class);

        await().atMost(Duration.ofSeconds(15))
                .pollInterval(Duration.ofSeconds(1))
                .untilAsserted(() -> {
                    var requests = wireMock.findAll(WireMock.postRequestedFor(urlEqualTo("/hook")));
                    assertThat(requests).isNotEmpty();

                    var signature = requests.get(0).getHeader("X-Webhook-Signature");
                    assertThat(signature).isNotNull().startsWith("sha256=");

                    var body = requests.get(0).getBodyAsString();
                    var expectedSignature = HmacSigner.sign(body, secret);
                    assertThat(signature).isEqualTo(expectedSignature);
                });
    }

    @Test
    void webhook_withUnsubscribedEvent_shouldNotDeliver() {
        WebhookEntity webhook = WebhookEntity.builder()
                .id(UUID.randomUUID())
                .url("http://localhost:" + wireMock.port() + "/specific")
                .secret("test-secret-specific-12345")
                .events("ProductDeleted")
                .active(true)
                .createdAt(java.time.Instant.now())
                .build();
        webhookRepository.save(webhook);

        wireMock.stubFor(post(urlEqualTo("/specific"))
                .willReturn(aResponse().withStatus(200)));

        restTemplate.exchange(
                "/api/products",
                HttpMethod.POST,
                new HttpEntity<>(new ProductRequest("No-Subscribe-" + UUID.randomUUID(), 10.0, 1), authHeaders()),
                ProductResponse.class);

        await().during(Duration.ofSeconds(5))
                .atMost(Duration.ofSeconds(8))
                .untilAsserted(() -> {
                    var requests = wireMock.findAll(WireMock.postRequestedFor(urlEqualTo("/specific")));
                    assertThat(requests).isEmpty();
                });
    }

    @Test
    void deactivate_shouldMarkWebhookInactive() {
        WebhookEntity webhook = WebhookEntity.builder()
                .id(UUID.randomUUID())
                .url("http://localhost:9999/hook")
                .secret("deactivate-secret-123456")
                .events("*")
                .active(true)
                .createdAt(java.time.Instant.now())
                .build();
        WebhookEntity saved = webhookRepository.save(webhook);

        ResponseEntity<Void> res = restTemplate.exchange(
                "/api/webhooks/" + saved.getId(),
                HttpMethod.DELETE,
                new HttpEntity<>(authHeaders()),
                Void.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        WebhookEntity updated = webhookRepository.findById(saved.getId()).orElseThrow();
        assertThat(updated.isActive()).isFalse();
    }

    @Test
    void hmacSigner_shouldProduceConsistentSignature() {
        String payload = "{\"event\":\"created\"}";
        String secret = "my-secret-key";

        String sig1 = HmacSigner.sign(payload, secret);
        String sig2 = HmacSigner.sign(payload, secret);

        assertThat(sig1).isEqualTo(sig2);
        assertThat(sig1).startsWith("sha256=");
        assertThat(sig1.length()).isEqualTo(71);
    }
}
