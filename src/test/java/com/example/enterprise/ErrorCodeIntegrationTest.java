package com.example.enterprise;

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
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ErrorCodeIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    private String token;

    @BeforeAll
    void login() {
        ResponseEntity<AuthResponse> res = restTemplate.postForEntity(
                "/api/auth/login",
                new LoginRequest("admin", "admin123"),
                AuthResponse.class);
        token = Objects.requireNonNull(res.getBody()).accessToken();
    }

    private HttpHeaders headers() {
        HttpHeaders h = new HttpHeaders();
        h.setBearerAuth(token);
        return h;
    }

    @Test
    void getProduct_notFound_shouldReturnErrorCode() {
        ResponseEntity<Map<String, Object>> res = restTemplate.exchange(
                "/api/products/" + UUID.randomUUID(),
                org.springframework.http.HttpMethod.GET,
                new HttpEntity<>(headers()),
                new org.springframework.core.ParameterizedTypeReference<>() {});

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(Objects.requireNonNull(res.getBody()).get("code")).isEqualTo("PRODUCT_NOT_FOUND");
    }

    @Test
    void invalidUuid_shouldReturnInvalidArgumentOrMalformedCode() {
        ResponseEntity<Map<String, Object>> res = restTemplate.exchange(
                "/api/products/not-a-uuid",
                org.springframework.http.HttpMethod.GET,
                new HttpEntity<>(headers()),
                new org.springframework.core.ParameterizedTypeReference<>() {});

        assertThat(res.getStatusCode().is4xxClientError()).isTrue();
    }

    @Test
    void errorCatalog_shouldReturnAllCodes() {
        ResponseEntity<List<Map<String, Object>>> res = restTemplate.exchange(
                "/api/errors",
                org.springframework.http.HttpMethod.GET,
                null,
                new org.springframework.core.ParameterizedTypeReference<>() {});

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(res.getBody()).isNotEmpty();
        assertThat(res.getBody().stream().map(m -> m.get("code")))
                .contains("PRODUCT_NOT_FOUND", "VALIDATION_FAILED", "UNAUTHORIZED");
    }
}
