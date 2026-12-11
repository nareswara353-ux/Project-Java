package com.example.enterprise;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SecurityHeadersIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void allResponses_shouldHaveSecurityHeaders() {
        ResponseEntity<String> response = restTemplate.getForEntity("/api/health", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getHeaders().getFirst("X-Content-Type-Options")).isEqualTo("nosniff");
        assertThat(response.getHeaders().getFirst("X-Frame-Options")).isEqualTo("DENY");
        assertThat(response.getHeaders().getFirst("X-XSS-Protection")).isEqualTo("1; mode=block");
        assertThat(response.getHeaders().getFirst("Referrer-Policy"))
                .isEqualTo("strict-origin-when-cross-origin");
        assertThat(response.getHeaders().getFirst("Permissions-Policy")).isNotNull();
        assertThat(response.getHeaders().getFirst("Content-Security-Policy"))
                .contains("default-src 'self'");
    }

    @Test
    void errorResponses_shouldAlsoHaveSecurityHeaders() {
        ResponseEntity<String> response = restTemplate.getForEntity("/api/unknown-endpoint", String.class);

        assertThat(response.getStatusCode().isError()).isTrue();
        assertThat(response.getHeaders().getFirst("X-Content-Type-Options")).isEqualTo("nosniff");
        assertThat(response.getHeaders().getFirst("X-Frame-Options")).isEqualTo("DENY");
    }
}
