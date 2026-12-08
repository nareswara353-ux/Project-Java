package com.example.enterprise;

import com.example.enterprise.interfaces.rest.dto.AuthResponse;
import com.example.enterprise.interfaces.rest.dto.LoginRequest;
import com.example.enterprise.interfaces.rest.dto.UserResponse;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AdminUserIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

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

    private HttpHeaders authHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(adminToken);
        return headers;
    }

    @Test
    void listUsers_shouldReturnPagedUsers() {
        ResponseEntity<Map<String, Object>> res = restTemplate.exchange(
                "/api/admin/users?page=0&size=10",
                HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                new ParameterizedTypeReference<>() {});

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(res.getBody()).isNotNull();
        assertThat(res.getBody()).containsKey("content");
        assertThat(res.getBody()).containsKey("totalElements");
    }

    @Test
    void getUser_shouldReturnUserDetails() {
        ResponseEntity<UserResponse[]> searchRes = restTemplate.exchange(
                "/api/admin/users",
                HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                new ParameterizedTypeReference<Map<String, Object>>() {})
                .getStatusCode() == HttpStatus.OK ? null : null;
        // find admin id via login response
        ResponseEntity<AuthResponse> loginRes = restTemplate.postForEntity(
                "/api/auth/login",
                new LoginRequest("user", "user123"),
                AuthResponse.class);
        assertThat(loginRes.getStatusCode()).isEqualTo(HttpStatus.OK);

        ResponseEntity<Map<String, Object>> list = restTemplate.exchange(
                "/api/admin/users?size=100",
                HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                new ParameterizedTypeReference<>() {});
        assertThat(list.getStatusCode()).isEqualTo(HttpStatus.OK);

        @SuppressWarnings("unchecked")
        var content = (java.util.List<Map<String, Object>>) list.getBody().get("content");
        var userId = (String) content.stream()
                .filter(u -> "user".equals(u.get("username")))
                .findFirst()
                .orElseThrow()
                .get("id");

        ResponseEntity<UserResponse> res = restTemplate.exchange(
                "/api/admin/users/" + userId,
                HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                UserResponse.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(res.getBody()).isNotNull();
        assertThat(res.getBody().username()).isEqualTo("user");
    }

    @Test
    void disableThenEnable_shouldToggleEnabledFlag() {
        ResponseEntity<Map<String, Object>> list = restTemplate.exchange(
                "/api/admin/users?size=100",
                HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                new ParameterizedTypeReference<>() {});
        @SuppressWarnings("unchecked")
        var content = (java.util.List<Map<String, Object>>) list.getBody().get("content");
        var userId = (String) content.stream()
                .filter(u -> "user".equals(u.get("username")))
                .findFirst()
                .orElseThrow()
                .get("id");

        ResponseEntity<UserResponse> disable = restTemplate.exchange(
                "/api/admin/users/" + userId + "/disable",
                HttpMethod.POST,
                new HttpEntity<>(authHeaders()),
                UserResponse.class);
        assertThat(disable.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(Objects.requireNonNull(disable.getBody()).enabled()).isFalse();

        ResponseEntity<UserResponse> enable = restTemplate.exchange(
                "/api/admin/users/" + userId + "/enable",
                HttpMethod.POST,
                new HttpEntity<>(authHeaders()),
                UserResponse.class);
        assertThat(enable.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(Objects.requireNonNull(enable.getBody()).enabled()).isTrue();
    }

    @Test
    void getUser_unknownId_shouldReturn404() {
        ResponseEntity<String> res = restTemplate.exchange(
                "/api/admin/users/" + UUID.randomUUID(),
                HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                String.class);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }
}
