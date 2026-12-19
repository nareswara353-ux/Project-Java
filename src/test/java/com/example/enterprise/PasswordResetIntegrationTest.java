package com.example.enterprise;

import com.example.enterprise.application.port.ResetTokenDelivery;
import com.example.enterprise.interfaces.rest.dto.AuthResponse;
import com.example.enterprise.interfaces.rest.dto.ForgotPasswordRequest;
import com.example.enterprise.interfaces.rest.dto.LoginRequest;
import com.example.enterprise.interfaces.rest.dto.RegisterRequest;
import com.example.enterprise.interfaces.rest.dto.ResetPasswordRequest;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PasswordResetIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @MockitoBean
    private ResetTokenDelivery tokenDelivery;

    private String registerFreshUser() {
        String username = "reset-" + UUID.randomUUID();
        ResponseEntity<AuthResponse> res = restTemplate.postForEntity(
                "/api/auth/register",
                new RegisterRequest(username, "originalPass123", null),
                AuthResponse.class);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return username;
    }

    @Test
    void fullPasswordResetFlow() {
        String username = registerFreshUser();
        String originalPassword = "originalPass123";
        String newPassword = "newPassword456";

        ResponseEntity<Void> forgotRes = restTemplate.postForEntity(
                "/api/auth/forgot-password",
                new ForgotPasswordRequest(username),
                Void.class);
        assertThat(forgotRes.getStatusCode()).isEqualTo(HttpStatus.OK);

        ArgumentCaptor<String> tokenCaptor = ArgumentCaptor.forClass(String.class);
        verify(tokenDelivery).deliver(eq(username), tokenCaptor.capture());
        String resetToken = tokenCaptor.getValue();
        assertThat(resetToken).hasSize(64);

        ResponseEntity<Void> resetRes = restTemplate.postForEntity(
                "/api/auth/reset-password",
                new ResetPasswordRequest(resetToken, newPassword),
                Void.class);
        assertThat(resetRes.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        ResponseEntity<String> oldLogin = restTemplate.postForEntity(
                "/api/auth/login",
                new LoginRequest(username, originalPassword),
                String.class);
        assertThat(oldLogin.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);

        ResponseEntity<AuthResponse> newLogin = restTemplate.postForEntity(
                "/api/auth/login",
                new LoginRequest(username, newPassword),
                AuthResponse.class);
        assertThat(newLogin.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void forgotPassword_unknownUser_shouldReturn200Silently() {
        ResponseEntity<Void> res = restTemplate.postForEntity(
                "/api/auth/forgot-password",
                new ForgotPasswordRequest("nonexistent-user-" + UUID.randomUUID()),
                Void.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void resetPassword_withInvalidToken_shouldReturn400() {
        ResponseEntity<String> res = restTemplate.postForEntity(
                "/api/auth/reset-password",
                new ResetPasswordRequest("invalid-token-xyz", "newPassword123"),
                String.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void resetPassword_sameTokenReuse_shouldFail() {
        String username = registerFreshUser();

        restTemplate.postForEntity("/api/auth/forgot-password",
                new ForgotPasswordRequest(username), Void.class);
        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
        verify(tokenDelivery).deliver(eq(username), captor.capture());
        String token = captor.getValue();

        ResponseEntity<Void> first = restTemplate.postForEntity(
                "/api/auth/reset-password",
                new ResetPasswordRequest(token, "newPassword123"),
                Void.class);
        assertThat(first.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        ResponseEntity<String> second = restTemplate.postForEntity(
                "/api/auth/reset-password",
                new ResetPasswordRequest(token, "anotherPass123"),
                String.class);
        assertThat(second.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void resetPassword_shortNewPassword_shouldReturn400() {
        ResponseEntity<String> res = restTemplate.postForEntity(
                "/api/auth/reset-password",
                new ResetPasswordRequest("any-token", "short"),
                String.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }
}
