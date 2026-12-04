package com.example.enterprise;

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

import java.util.Objects;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ApiVersioningIntegrationTest {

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

    private HttpHeaders authHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(token);
        return headers;
    }

    @Test
    void v1Path_ShouldReturnDataWithV1VersionHeader() {
        ResponseEntity<ProductResponse[]> res = restTemplate.exchange(
                "/api/v1/products",
                HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                ProductResponse[].class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(res.getHeaders().getFirst("X-API-Version")).isEqualTo("v1");
        assertThat(res.getHeaders().getFirst("X-Deprecated")).isEqualTo("false");
        assertThat(res.getHeaders().getFirst("Deprecation")).isNull();
    }

    @Test
    void legacyPath_ShouldReturnSameDataWithDeprecationHeaders() {
        ResponseEntity<ProductResponse[]> res = restTemplate.exchange(
                "/api/products",
                HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                ProductResponse[].class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(res.getHeaders().getFirst("X-API-Version")).isEqualTo("legacy");
        assertThat(res.getHeaders().getFirst("X-Deprecated")).isEqualTo("true");
        assertThat(res.getHeaders().getFirst("Deprecation")).isEqualTo("true");
        assertThat(res.getHeaders().getFirst("Sunset")).isNotNull();
        assertThat(res.getHeaders().getFirst("Link"))
                .contains("rel=\"successor-version\"")
                .contains("/api/v1/products");
    }

    @Test
    void createProduct_viaV1_ShouldWork() {
        ProductRequest request = new ProductRequest("V1-Product-" + UUID.randomUUID(), 55.0, 2);

        ResponseEntity<ProductResponse> res = restTemplate.exchange(
                "/api/v1/products",
                HttpMethod.POST,
                new HttpEntity<>(request, authHeaders()),
                ProductResponse.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(res.getBody()).isNotNull();
        assertThat(res.getHeaders().getFirst("X-API-Version")).isEqualTo("v1");
    }

    @Test
    void authEndpoint_ShouldNotHaveVersionHeaders() {
        ResponseEntity<AuthResponse> res = restTemplate.postForEntity(
                "/api/auth/login",
                new LoginRequest("admin", "admin123"),
                AuthResponse.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(res.getHeaders().getFirst("X-API-Version")).isNull();
    }
}
