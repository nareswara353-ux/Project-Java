package com.example.enterprise;

import com.example.enterprise.interfaces.rest.dto.AdminStatsResponse;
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
import org.springframework.http.ResponseEntity;

import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AdminStatsIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    private String adminToken;
    private String userToken;

    @BeforeAll
    void setUp() {
        ResponseEntity<AuthResponse> adminLogin = restTemplate.postForEntity(
                "/api/auth/login",
                new LoginRequest("admin", "admin123"),
                AuthResponse.class);
        assertThat(adminLogin.getStatusCode()).isEqualTo(HttpStatus.OK);
        adminToken = Objects.requireNonNull(adminLogin.getBody()).accessToken();

        ResponseEntity<AuthResponse> userLogin = restTemplate.postForEntity(
                "/api/auth/login",
                new LoginRequest("user", "user123"),
                AuthResponse.class);
        assertThat(userLogin.getStatusCode()).isEqualTo(HttpStatus.OK);
        userToken = Objects.requireNonNull(userLogin.getBody()).accessToken();
    }

    private HttpHeaders authHeaders(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        return headers;
    }

    @Test
    void getStats_asAdmin_shouldReturnFullStats() {
        ResponseEntity<AdminStatsResponse> res = restTemplate.exchange(
                "/api/admin/stats",
                HttpMethod.GET,
                new HttpEntity<>(authHeaders(adminToken)),
                AdminStatsResponse.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(res.getBody()).isNotNull();
        assertThat(res.getBody().totalUsers()).isGreaterThanOrEqualTo(2);
        assertThat(res.getBody().totalAdmins()).isGreaterThanOrEqualTo(1);
        assertThat(res.getBody().generatedAt()).isNotNull();
    }

    @Test
    void getStats_asUser_shouldReturn403() {
        ResponseEntity<String> res = restTemplate.exchange(
                "/api/admin/stats",
                HttpMethod.GET,
                new HttpEntity<>(authHeaders(userToken)),
                String.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void getStats_withoutToken_shouldReturn401() {
        ResponseEntity<String> res = restTemplate.getForEntity("/api/admin/stats", String.class);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void getStats_viaV1Path_shouldWork() {
        ResponseEntity<AdminStatsResponse> res = restTemplate.exchange(
                "/api/v1/admin/stats",
                HttpMethod.GET,
                new HttpEntity<>(authHeaders(adminToken)),
                AdminStatsResponse.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(res.getBody()).isNotNull();
    }
}
