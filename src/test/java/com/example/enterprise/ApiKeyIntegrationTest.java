package com.example.enterprise;

import com.example.enterprise.interfaces.rest.dto.ApiKeyCreateRequest;
import com.example.enterprise.interfaces.rest.dto.ApiKeyCreateResponse;
import com.example.enterprise.interfaces.rest.dto.AuthResponse;
import com.example.enterprise.interfaces.rest.dto.LoginRequest;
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
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ApiKeyIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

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

    private HttpHeaders adminHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(adminToken);
        return headers;
    }

    private ApiKeyCreateResponse createApiKey(Set<String> scopes) {
        ResponseEntity<ApiKeyCreateResponse> res = restTemplate.exchange(
                "/api/admin/api-keys",
                HttpMethod.POST,
                new HttpEntity<>(new ApiKeyCreateRequest("test-key-" + System.nanoTime(), scopes, 24L), adminHeaders()),
                ApiKeyCreateResponse.class);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return Objects.requireNonNull(res.getBody());
    }

    @Test
    void createApiKey_shouldReturnPlainKeyOnce() {
        ApiKeyCreateResponse response = createApiKey(Set.of("admin"));

        assertThat(response.plainKey()).startsWith("pk_");
        assertThat(response.plainKey().length()).isEqualTo(3 + 64);
        assertThat(response.apiKey().keyPrefix()).isEqualTo(response.plainKey().substring(0, 11));
        assertThat(response.apiKey().active()).isTrue();
        assertThat(response.apiKey().scopes()).containsExactly("admin");
    }

    @Test
    void apiKey_withAdminScope_shouldAccessAdminEndpoint() {
        ApiKeyCreateResponse response = createApiKey(Set.of("admin"));

        HttpHeaders apiKeyHeaders = new HttpHeaders();
        apiKeyHeaders.set("X-API-Key", response.plainKey());

        ResponseEntity<String> statsRes = restTemplate.exchange(
                "/api/admin/stats",
                HttpMethod.GET,
                new HttpEntity<>(apiKeyHeaders),
                String.class);

        assertThat(statsRes.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void apiKey_withUserScope_shouldAccessReadOnlyEndpoints() {
        ApiKeyCreateResponse response = createApiKey(Set.of("user"));

        HttpHeaders apiKeyHeaders = new HttpHeaders();
        apiKeyHeaders.set("X-API-Key", response.plainKey());

        ResponseEntity<String> productsRes = restTemplate.exchange(
                "/api/products",
                HttpMethod.GET,
                new HttpEntity<>(apiKeyHeaders),
                String.class);
        assertThat(productsRes.getStatusCode()).isEqualTo(HttpStatus.OK);

        ResponseEntity<String> adminRes = restTemplate.exchange(
                "/api/admin/stats",
                HttpMethod.GET,
                new HttpEntity<>(apiKeyHeaders),
                String.class);
        assertThat(adminRes.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void invalidApiKey_shouldReturn401() {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-API-Key", "pk_invalidinvalidinvalidinvalidinvalidinvalidinvalidinvalid");

        ResponseEntity<String> res = restTemplate.exchange(
                "/api/products", HttpMethod.GET, new HttpEntity<>(headers), String.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void revokedApiKey_shouldReturn401() {
        ApiKeyCreateResponse response = createApiKey(Set.of("user"));

        restTemplate.exchange(
                "/api/admin/api-keys/" + response.apiKey().id(),
                HttpMethod.DELETE,
                new HttpEntity<>(adminHeaders()),
                Void.class);

        HttpHeaders headers = new HttpHeaders();
        headers.set("X-API-Key", response.plainKey());

        ResponseEntity<String> res = restTemplate.exchange(
                "/api/products", HttpMethod.GET, new HttpEntity<>(headers), String.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void listApiKeys_shouldNotExposePlainKeyOrHash() {
        createApiKey(Set.of("user"));

        ResponseEntity<String> res = restTemplate.exchange(
                "/api/admin/api-keys", HttpMethod.GET, new HttpEntity<>(adminHeaders()), String.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(res.getBody()).doesNotContain("pk_").doesNotContain("keyHash");
    }
}
