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
class HttpCachingIntegrationTest {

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
    void getProducts_ShouldReturnETagHeader() {
        ResponseEntity<String> res = restTemplate.exchange(
                "/api/products",
                HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                String.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        String etag = res.getHeaders().getFirst("ETag");
        assertThat(etag).isNotNull();
        assertThat(etag).startsWith("\"");
        assertThat(etag).endsWith("\"");
    }

    @Test
    void getProducts_withMatchingIfNoneMatch_ShouldReturn304() {
        ResponseEntity<String> first = restTemplate.exchange(
                "/api/products",
                HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                String.class);
        String etag = first.getHeaders().getFirst("ETag");
        assertThat(etag).isNotNull();

        HttpHeaders conditionalHeaders = authHeaders();
        conditionalHeaders.set("If-None-Match", etag);

        ResponseEntity<String> second = restTemplate.exchange(
                "/api/products",
                HttpMethod.GET,
                new HttpEntity<>(conditionalHeaders),
                String.class);

        assertThat(second.getStatusCode()).isEqualTo(HttpStatus.NOT_MODIFIED);
        assertThat(second.getBody()).isNullOrEmpty();
    }

    @Test
    void getProducts_withStaleIfNoneMatch_ShouldReturn200() {
        HttpHeaders headers = authHeaders();
        headers.set("If-None-Match", "\"stale-etag-value-xxx\"");

        ResponseEntity<String> res = restTemplate.exchange(
                "/api/products",
                HttpMethod.GET,
                new HttpEntity<>(headers),
                String.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(res.getBody()).isNotEmpty();
    }

    @Test
    void getProduct_ShouldReturnCacheControlPublic() {
        ResponseEntity<String> res = restTemplate.exchange(
                "/api/products",
                HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                String.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        String cacheControl = res.getHeaders().getFirst("Cache-Control");
        assertThat(cacheControl).isNotNull();
        assertThat(cacheControl).contains("public");
        assertThat(cacheControl).contains("max-age=60");
        assertThat(cacheControl).contains("must-revalidate");

        String vary = res.getHeaders().getFirst("Vary");
        assertThat(vary).contains("Authorization");
    }

    @Test
    void authEndpoint_ShouldReturnNoStore() {
        ResponseEntity<AuthResponse> res = restTemplate.postForEntity(
                "/api/auth/login",
                new LoginRequest("admin", "admin123"),
                AuthResponse.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        String cacheControl = res.getHeaders().getFirst("Cache-Control");
        assertThat(cacheControl).isNotNull();
        assertThat(cacheControl).contains("no-store");
    }

    @Test
    void mutationEndpoint_ShouldReturnNoStore() {
        ProductRequest request = new ProductRequest("Cache-Test-" + UUID.randomUUID(), 10.0, 1);

        ResponseEntity<ProductResponse> res = restTemplate.exchange(
                "/api/products",
                HttpMethod.POST,
                new HttpEntity<>(request, authHeaders()),
                ProductResponse.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        String cacheControl = res.getHeaders().getFirst("Cache-Control");
        assertThat(cacheControl).isNotNull();
        assertThat(cacheControl).contains("no-store");
    }

    @Test
    void v1GetProducts_ShouldSupportEtagCaching() {
        ResponseEntity<String> first = restTemplate.exchange(
                "/api/v1/products",
                HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                String.class);
        String etag = first.getHeaders().getFirst("ETag");
        assertThat(etag).isNotNull();

        HttpHeaders condHeaders = authHeaders();
        condHeaders.set("If-None-Match", etag);

        ResponseEntity<String> second = restTemplate.exchange(
                "/api/v1/products",
                HttpMethod.GET,
                new HttpEntity<>(condHeaders),
                String.class);

        assertThat(second.getStatusCode()).isEqualTo(HttpStatus.NOT_MODIFIED);
    }
}
