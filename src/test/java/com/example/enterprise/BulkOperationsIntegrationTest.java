package com.example.enterprise;

import com.example.enterprise.interfaces.rest.dto.AuthResponse;
import com.example.enterprise.interfaces.rest.dto.LoginRequest;
import com.example.enterprise.interfaces.rest.dto.ProductBulkDeleteRequest;
import com.example.enterprise.interfaces.rest.dto.ProductBulkUpdateRequest;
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

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class BulkOperationsIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    private String token;

    @BeforeAll
    void login() {
        ResponseEntity<AuthResponse> res = restTemplate.postForEntity(
                "/api/auth/login",
                new LoginRequest("admin", "admin123"),
                AuthResponse.class);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        token = Objects.requireNonNull(res.getBody()).accessToken();
    }

    private HttpHeaders headers() {
        HttpHeaders h = new HttpHeaders();
        h.setContentType(MediaType.APPLICATION_JSON);
        h.setBearerAuth(token);
        return h;
    }

    private ProductResponse create(String name) {
        ResponseEntity<ProductResponse> res = restTemplate.exchange(
                "/api/products",
                HttpMethod.POST,
                new HttpEntity<>(new ProductRequest(name, 10.0, 1), headers()),
                ProductResponse.class);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return Objects.requireNonNull(res.getBody());
    }

    @Test
    void bulkUpdate_allValid_shouldSucceed() {
        ProductResponse p1 = create("BulkUpdateA-" + UUID.randomUUID());
        ProductResponse p2 = create("BulkUpdateB-" + UUID.randomUUID());

        var request = new ProductBulkUpdateRequest(List.of(
                new ProductBulkUpdateRequest.Item(p1.id(), p1.name(), 99.99, 5),
                new ProductBulkUpdateRequest.Item(p2.id(), p2.name(), 88.88, 10)
        ));

        ResponseEntity<Map<String, Object>> res = restTemplate.exchange(
                "/api/products/bulk",
                HttpMethod.PATCH,
                new HttpEntity<>(request, headers()),
                new org.springframework.core.ParameterizedTypeReference<>() {});

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(Objects.requireNonNull(res.getBody()).get("succeeded")).isEqualTo(2);
        assertThat(res.getBody().get("failed")).isEqualTo(0);
    }

    @Test
    void bulkUpdate_mixedValidInvalid_shouldPartialSuccess() {
        ProductResponse valid = create("BulkMixed-" + UUID.randomUUID());

        var request = new ProductBulkUpdateRequest(List.of(
                new ProductBulkUpdateRequest.Item(valid.id(), valid.name(), 50.0, 3),
                new ProductBulkUpdateRequest.Item(UUID.randomUUID(), "Ghost", 10.0, 1)
        ));

        ResponseEntity<Map<String, Object>> res = restTemplate.exchange(
                "/api/products/bulk",
                HttpMethod.PATCH,
                new HttpEntity<>(request, headers()),
                new org.springframework.core.ParameterizedTypeReference<>() {});

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(Objects.requireNonNull(res.getBody()).get("succeeded")).isEqualTo(1);
        assertThat(res.getBody().get("failed")).isEqualTo(1);
    }

    @Test
    void bulkDelete_allValid_shouldSoftDelete() {
        ProductResponse p1 = create("BulkDelA-" + UUID.randomUUID());
        ProductResponse p2 = create("BulkDelB-" + UUID.randomUUID());

        var request = new ProductBulkDeleteRequest(List.of(p1.id(), p2.id()));

        ResponseEntity<Map<String, Object>> res = restTemplate.exchange(
                "/api/products/bulk",
                HttpMethod.DELETE,
                new HttpEntity<>(request, headers()),
                new org.springframework.core.type.AnnotatedTypeMetadata.class == null
                        ? null : new org.springframework.core.ParameterizedTypeReference<>() {});

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(Objects.requireNonNull(res.getBody()).get("succeeded")).isEqualTo(2);
    }

    @Test
    void bulkUpdate_exceedsLimit_shouldReturn400() {
        var items = new java.util.ArrayList<ProductBulkUpdateRequest.Item>();
        for (int i = 0; i < 101; i++) {
            items.add(new ProductBulkUpdateRequest.Item(UUID.randomUUID(), "P" + i, 10.0, 1));
        }
        var request = new ProductBulkUpdateRequest(items);

        ResponseEntity<String> res = restTemplate.exchange(
                "/api/products/bulk",
                HttpMethod.PATCH,
                new HttpEntity<>(request, headers()),
                String.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void bulkDelete_exceedsLimit_shouldReturn400() {
        var ids = new java.util.ArrayList<UUID>();
        for (int i = 0; i < 101; i++) ids.add(UUID.randomUUID());
        var request = new ProductBulkDeleteRequest(ids);

        ResponseEntity<String> res = restTemplate.exchange(
                "/api/products/bulk",
                HttpMethod.DELETE,
                new HttpEntity<>(request, headers()),
                String.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }
}
