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
import org.springframework.cache.CacheManager;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class CacheWarmingIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private CacheManager cacheManager;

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

    private HttpHeaders headers() {
        HttpHeaders h = new HttpHeaders();
        h.setContentType(MediaType.APPLICATION_JSON);
        h.setBearerAuth(adminToken);
        return h;
    }

    @Test
    void warmCache_shouldReturnStats() {
        var productsCache = cacheManager.getCache("products");
        assertThat(productsCache).isNotNull();
        productsCache.clear();

        ResponseEntity<Map<String, Object>> res = restTemplate.exchange(
                "/api/admin/cache/warm",
                HttpMethod.POST,
                new HttpEntity<>(headers()),
                new ParameterizedTypeReference<>() {});

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(res.getBody()).isNotNull();
        assertThat(res.getBody()).containsKey("warmed");
        assertThat(res.getBody()).containsKey("failed");
        assertThat(res.getBody()).containsKey("durationMs");
    }

    @Test
    void warmCache_shouldPopulateCacheWithExistingProducts() {
        var created = restTemplate.exchange(
                "/api/products",
                HttpMethod.POST,
                new HttpEntity<>(new ProductRequest("Warm-Test-" + UUID.randomUUID(), 42.0, 1), headers()),
                ProductResponse.class);
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        UUID productId = Objects.requireNonNull(created.getBody()).id();

        var productsCache = cacheManager.getCache("products");
        assertThat(productsCache).isNotNull();
        productsCache.clear();

        restTemplate.exchange(
                "/api/admin/cache/warm",
                HttpMethod.POST,
                new HttpEntity<>(headers()),
                new ParameterizedTypeReference<Map<String, Object>>() {});

        assertThat(productsCache.get(productId)).isNotNull();
    }

    @Test
    void warmCache_asNonAdmin_shouldReturn403() {
        ResponseEntity<AuthResponse> userLogin = restTemplate.postForEntity(
                "/api/auth/login",
                new LoginRequest("user", "user123"),
                AuthResponse.class);
        assertThat(userLogin.getStatusCode()).isEqualTo(HttpStatus.OK);
        String userToken = Objects.requireNonNull(userLogin.getBody()).accessToken();

        HttpHeaders userHeaders = new HttpHeaders();
        userHeaders.setBearerAuth(userToken);

        ResponseEntity<String> res = restTemplate.exchange(
                "/api/admin/cache/warm",
                HttpMethod.POST,
                new HttpEntity<>(userHeaders),
                String.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }
}
