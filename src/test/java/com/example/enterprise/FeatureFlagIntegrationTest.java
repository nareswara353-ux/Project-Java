package com.example.enterprise;

import com.example.enterprise.interfaces.rest.dto.AuthResponse;
import com.example.enterprise.interfaces.rest.dto.FeatureFlagUpdateRequest;
import com.example.enterprise.interfaces.rest.dto.LoginRequest;
import com.example.enterprise.interfaces.rest.dto.ProductBulkRequest;
import com.example.enterprise.interfaces.rest.dto.ProductRequest;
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

import java.util.List;
import java.util.Objects;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class FeatureFlagIntegrationTest {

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

    @AfterAll
    void restoreFlag() {
        upsertFeature("bulk-import", true, 100);
    }

    private HttpHeaders authHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(token);
        return headers;
    }

    private void upsertFeature(String name, boolean enabled, int rollout) {
        restTemplate.exchange(
                "/api/admin/feature-flags",
                HttpMethod.PUT,
                new HttpEntity<>(new FeatureFlagUpdateRequest(name, enabled, rollout, "test"), authHeaders()),
                String.class);
        // wait for cache expiry - trigger by waiting 100ms (cache TTL is 30s though... hmm)
        // Actually CachedFeatureFlagService invalidates cache on upsert. Good.
    }

    @Test
    void listFeatureFlags_shouldReturnSeeded() {
        ResponseEntity<String> res = restTemplate.exchange(
                "/api/admin/feature-flags",
                HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                String.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(res.getBody())
                .contains("bulk-import")
                .contains("advanced-filter");
    }

    @Test
    void bulkImport_whenFeatureDisabled_shouldReturn503() {
        upsertFeature("bulk-import", false, 0);

        ProductBulkRequest request = new ProductBulkRequest(List.of(
                new ProductRequest("FF-Disabled-" + UUID.randomUUID(), 10.0, 1)
        ));

        ResponseEntity<String> res = restTemplate.exchange(
                "/api/products/bulk",
                HttpMethod.POST,
                new HttpEntity<>(request, authHeaders()),
                String.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(res.getBody()).contains("bulk-import");
    }

    @Test
    void bulkImport_whenFeatureEnabled_shouldWork() {
        upsertFeature("bulk-import", true, 100);

        ProductBulkRequest request = new ProductBulkRequest(List.of(
                new ProductRequest("FF-Enabled-" + UUID.randomUUID(), 10.0, 1)
        ));

        ResponseEntity<String> res = restTemplate.exchange(
                "/api/products/bulk",
                HttpMethod.POST,
                new HttpEntity<>(request, authHeaders()),
                String.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void advancedFilter_whenFeatureDisabled_shouldReturn503() {
        upsertFeature("advanced-filter", false, 0);

        ResponseEntity<String> res = restTemplate.exchange(
                "/api/products/filter?minPrice=10",
                HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                String.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);

        upsertFeature("advanced-filter", true, 100);
    }
}
