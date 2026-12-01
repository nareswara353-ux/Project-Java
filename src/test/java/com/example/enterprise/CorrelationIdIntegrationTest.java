package com.example.enterprise;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CorrelationIdIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void healthEndpoint_WithoutCorrelationId_ShouldGenerateOne() {
        ResponseEntity<String> response = restTemplate.getForEntity("/api/health", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        String correlationId = response.getHeaders().getFirst("X-Correlation-Id");
        assertThat(correlationId).isNotBlank();
        assertThat(correlationId).matches("[A-Za-z0-9_-]{8,128}");
    }

    @Test
    void healthEndpoint_WithValidCorrelationId_ShouldEchoIt() {
        String correlationId = "test-" + UUID.randomUUID();
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-Correlation-Id", correlationId);

        ResponseEntity<String> response = restTemplate.exchange(
                "/api/health",
                org.springframework.http.HttpMethod.GET,
                new org.springframework.http.HttpEntity<>(headers),
                String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getHeaders().getFirst("X-Correlation-Id")).isEqualTo(correlationId);
    }

    @Test
    void healthEndpoint_WithInvalidCorrelationId_ShouldGenerateNew() {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-Correlation-Id", "short");

        ResponseEntity<String> response = restTemplate.exchange(
                "/api/health",
                org.springframework.http.HttpMethod.GET,
                new org.springframework.http.HttpEntity<>(headers),
                String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        String responseId = response.getHeaders().getFirst("X-Correlation-Id");
        assertThat(responseId).isNotBlank().isNotEqualTo("short");
        assertThat(responseId).matches("[A-Za-z0-9_-]{8,128}");
    }
}
