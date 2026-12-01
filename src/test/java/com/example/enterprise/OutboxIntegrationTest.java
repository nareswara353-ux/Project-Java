package com.example.enterprise;

import com.example.enterprise.infrastructure.outbox.OutboxEventEntity;
import com.example.enterprise.infrastructure.outbox.OutboxEventJpaRepository;
import com.example.enterprise.infrastructure.outbox.OutboxStatus;
import com.example.enterprise.interfaces.rest.dto.AuthResponse;
import com.example.enterprise.interfaces.rest.dto.LoginRequest;
import com.example.enterprise.interfaces.rest.dto.ProductRequest;
import com.example.enterprise.interfaces.rest.dto.ProductResponse;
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
import java.util.Objects;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class OutboxIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private OutboxEventJpaRepository outboxRepository;

    private String adminToken;

    @BeforeAll
    void login() {
        ResponseEntity<AuthResponse> res = restTemplate.postForEntity(
                "/api/auth/login",
                new LoginRequest("admin", "admin123"),
                AuthResponse.class);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        adminToken = Objects.requireNonNull(res.getBody()).accessToken();
    }

    private HttpHeaders authHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(adminToken);
        return headers;
    }

    @Test
    void createProduct_ShouldWriteOutboxEvent() {
        ResponseEntity<ProductResponse> response = restTemplate.exchange(
                "/api/products",
                HttpMethod.POST,
                new HttpEntity<>(new ProductRequest("Outbox-Test-" + UUID.randomUUID(), 99.0, 1), authHeaders()),
                ProductResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isNotNull();
        UUID productId = response.getBody().id();

        List<OutboxEventEntity> events = outboxRepository.findAll().stream()
                .filter(e -> e.getAggregateId().equals(productId))
                .toList();

        assertThat(events).hasSizeGreaterThanOrEqualTo(1);
        assertThat(events).allMatch(e -> e.getEventType().contains("ProductEvent$ProductCreated"));
        assertThat(events).anyMatch(e ->
                e.getStatus() == OutboxStatus.PENDING || e.getStatus() == OutboxStatus.DELIVERED);
    }

    @Test
    void outboxProcessor_ShouldDeliverPendingEvents() {
        ResponseEntity<ProductResponse> response = restTemplate.exchange(
                "/api/products",
                HttpMethod.POST,
                new HttpEntity<>(new ProductRequest("Outbox-Deliver-" + UUID.randomUUID(), 50.0, 2), authHeaders()),
                ProductResponse.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        UUID productId = Objects.requireNonNull(response.getBody()).id();

        await().atMost(Duration.ofSeconds(20))
                .pollInterval(Duration.ofSeconds(1))
                .untilAsserted(() -> {
                    List<OutboxEventEntity> events = outboxRepository.findAll().stream()
                            .filter(e -> e.getAggregateId().equals(productId))
                            .toList();
                    assertThat(events).isNotEmpty();
                    assertThat(events).anyMatch(e -> e.getStatus() == OutboxStatus.DELIVERED);
                });
    }

    @Test
    void updateProduct_ShouldWriteOutboxEvent() {
        ResponseEntity<ProductResponse> created = restTemplate.exchange(
                "/api/products",
                HttpMethod.POST,
                new HttpEntity<>(new ProductRequest("Outbox-Update-" + UUID.randomUUID(), 10.0, 1), authHeaders()),
                ProductResponse.class);
        assertThat(created.getBody()).isNotNull();
        UUID productId = created.getBody().id();

        restTemplate.exchange(
                "/api/products/" + productId,
                HttpMethod.PUT,
                new HttpEntity<>(new ProductRequest("Outbox-Update-Renamed-" + UUID.randomUUID(), 15.0, 2), authHeaders()),
                ProductResponse.class);

        List<OutboxEventEntity> events = outboxRepository.findAll().stream()
                .filter(e -> e.getAggregateId().equals(productId))
                .toList();

        assertThat(events).anyMatch(e -> e.getEventType().contains("ProductUpdated"));
    }

    @Test
    void deleteProduct_ShouldWriteOutboxEvent() {
        ResponseEntity<ProductResponse> created = restTemplate.exchange(
                "/api/products",
                HttpMethod.POST,
                new HttpEntity<>(new ProductRequest("Outbox-Delete-" + UUID.randomUUID(), 20.0, 1), authHeaders()),
                ProductResponse.class);
        UUID productId = Objects.requireNonNull(created.getBody()).id();

        restTemplate.exchange(
                "/api/products/" + productId,
                HttpMethod.DELETE,
                new HttpEntity<>(authHeaders()),
                Void.class);

        List<OutboxEventEntity> events = outboxRepository.findAll().stream()
                .filter(e -> e.getAggregateId().equals(productId))
                .toList();

        assertThat(events).anyMatch(e -> e.getEventType().contains("ProductDeleted"));
    }

    @Test
    void outboxTable_ShouldStoreValidJsonPayload() {
        ResponseEntity<ProductResponse> created = restTemplate.exchange(
                "/api/products",
                HttpMethod.POST,
                new HttpEntity<>(new ProductRequest("Outbox-Json-" + UUID.randomUUID(), 5.0, 1), authHeaders()),
                ProductResponse.class);
        UUID productId = Objects.requireNonNull(created.getBody()).id();

        List<OutboxEventEntity> events = outboxRepository.findAll().stream()
                .filter(e -> e.getAggregateId().equals(productId))
                .toList();

        assertThat(events).isNotEmpty();
        assertThat(events.get(0).getPayload()).contains("\"product\"");
        assertThat(events.get(0).getCreatedAt()).isNotNull();
    }
}
