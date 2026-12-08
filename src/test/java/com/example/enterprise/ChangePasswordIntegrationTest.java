package com.example.enterprise;

import com.example.enterprise.interfaces.rest.dto.AuthResponse;
import com.example.enterprise.interfaces.rest.dto.ChangePasswordRequest;
import com.example.enterprise.interfaces.rest.dto.LoginRequest;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestMethodOrder;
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

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ChangePasswordIntegrationTest {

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
    @Order(1)
    void changePassword_withWrongCurrent_shouldReturn401() {
        ResponseEntity<String> res = restTemplate.exchange(
                "/api/auth/change-password",
                HttpMethod.POST,
                new HttpEntity<>(new ChangePasswordRequest("wrong-pass", "newPassword123"), authHeaders()),
                String.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @Order(2)
    void changePassword_withSamePassword_shouldReturn400() {
        ResponseEntity<String> res = restTemplate.exchange(
                "/api/auth/change-password",
                HttpMethod.POST,
                new HttpEntity<>(new ChangePasswordRequest("admin123", "admin123"), authHeaders()),
                String.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    @Order(3)
    void changePassword_withShortNew_shouldReturn400() {
        ResponseEntity<String> res = restTemplate.exchange(
                "/api/auth/change-password",
                HttpMethod.POST,
                new HttpEntity<>(new ChangePasswordRequest("admin123", "short"), authHeaders()),
                String.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    @Order(4)
    void changePassword_withValid_shouldReturn204AndOldPasswordFails() {
        ResponseEntity<Void> changeRes = restTemplate.exchange(
                "/api/auth/change-password",
                HttpMethod.POST,
                new HttpEntity<>(new ChangePasswordRequest("admin123", "newAdmin456"), authHeaders()),
                Void.class);
        assertThat(changeRes.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        ResponseEntity<String> oldLogin = restTemplate.postForEntity(
                "/api/auth/login",
                new LoginRequest("admin", "admin123"),
                String.class);
        assertThat(oldLogin.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);

        ResponseEntity<AuthResponse> newLogin = restTemplate.postForEntity(
                "/api/auth/login",
                new LoginRequest("admin", "newAdmin456"),
                AuthResponse.class);
        assertThat(newLogin.getStatusCode()).isEqualTo(HttpStatus.OK);

        String newToken = Objects.requireNonNull(newLogin.getBody()).accessToken();
        HttpHeaders restoreHeaders = new HttpHeaders();
        restoreHeaders.setContentType(MediaType.APPLICATION_JSON);
        restoreHeaders.setBearerAuth(newToken);

        ResponseEntity<Void> restore = restTemplate.exchange(
                "/api/auth/change-password",
                HttpMethod.POST,
                new HttpEntity<>(new ChangePasswordRequest("newAdmin456", "admin123"), restoreHeaders),
                Void.class);
        assertThat(restore.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    }
}
