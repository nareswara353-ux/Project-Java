package com.example.enterprise;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class HealthProbesIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void livenessProbe_shouldReturnUp() {
        ResponseEntity<String> res = restTemplate.getForEntity(
                "/api/actuator/health/liveness", String.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(res.getBody()).contains("\"status\":\"UP\"");
    }

    @Test
    void readinessProbe_shouldReturnUpWithDetails() {
        ResponseEntity<String> res = restTemplate.getForEntity(
                "/api/actuator/health/readiness", String.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(res.getBody()).contains("\"status\":\"UP\"");
        assertThat(res.getBody()).contains("db");
    }

    @Test
    void probes_shouldBeAccessibleWithoutAuth() {
        assertThat(restTemplate.getForEntity("/api/actuator/health/liveness", String.class)
                .getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(restTemplate.getForEntity("/api/actuator/health/readiness", String.class)
                .getStatusCode()).isEqualTo(HttpStatus.OK);
    }
}
