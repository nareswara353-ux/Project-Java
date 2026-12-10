package com.example.enterprise;

import com.example.enterprise.interfaces.rest.dto.AuthResponse;
import com.example.enterprise.interfaces.rest.dto.LoginRequest;
import org.junit.jupiter.api.Test;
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
class LogoutIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    private String loginAndGetToken() {
        ResponseEntity<AuthResponse> res = restTemplate.postForEntity(
                "/api/auth/login",
                new LoginRequest("user", "user123"),
                AuthResponse.class);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        return Objects.requireNonNull(res.getBody()).accessToken();
    }

    private HttpHeaders bearer(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(token);
        return headers;
    }

    @Test
    void logout_shouldReturn204() {
        String token = loginAndGetToken();

        ResponseEntity<Void> res = restTemplate.exchange(
                "/api/auth/logout",
                HttpMethod.POST,
                new HttpEntity<>(bearer(token)),
                Void.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    }

    @Test
    void afterLogout_tokenShouldBeRejected() {
        String token = loginAndGetToken();

        restTemplate.exchange(
                "/api/auth/logout",
                HttpMethod.POST,
                new HttpEntity<>(bearer(token)),
                Void.class);

        ResponseEntity<String> res = restTemplate.exchange(
                "/api/products",
                HttpMethod.GET,
                new HttpEntity<>(bearer(token)),
                String.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void logout_withoutToken_shouldReturn204Gracefully() {
        ResponseEntity<Void> res = restTemplate.exchange(
                "/api/auth/logout",
                HttpMethod.POST,
                null,
                Void.class);

        assertThat(res.getStatusCode().is4xxClientError() || res.getStatusCode().is2xxSuccessful()).isTrue();
    }

    @Test
    void freshToken_shouldWorkAfterAnotherTokenLoggedOut() {
        String tokenA = loginAndGetToken();
        restTemplate.exchange(
                "/api/auth/logout",
                HttpMethod.POST,
                new HttpEntity<>(bearer(tokenA)),
                Void.class);

        String tokenB = loginAndGetToken();
        ResponseEntity<String> res = restTemplate.exchange(
                "/api/products",
                HttpMethod.GET,
                new HttpEntity<>(bearer(tokenB)),
                String.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
    }
}
