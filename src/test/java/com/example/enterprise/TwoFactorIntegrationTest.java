package com.example.enterprise;

import com.example.enterprise.interfaces.rest.dto.AuthResponse;
import com.example.enterprise.interfaces.rest.dto.LoginRequest;
import com.example.enterprise.interfaces.rest.dto.RegisterRequest;
import com.example.enterprise.interfaces.rest.dto.TotpCodeRequest;
import com.example.enterprise.interfaces.rest.dto.TotpSetupResponse;
import com.example.enterprise.interfaces.rest.dto.TwoFactorVerifyRequest;
import dev.samstevens.totp.code.DefaultCodeGenerator;
import dev.samstevens.totp.time.SystemTimeProvider;
import dev.samstevens.totp.time.TimeProvider;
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
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class TwoFactorIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    private String username;
    private String password;
    private String userToken;
    private String totpSecret;

    @BeforeAll
    void setUp() {
        username = "twofa-" + UUID.randomUUID();
        password = "twoFaPass123";

        ResponseEntity<AuthResponse> reg = restTemplate.postForEntity(
                "/api/auth/register",
                new RegisterRequest(username, password, null),
                AuthResponse.class);
        assertThat(reg.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        userToken = Objects.requireNonNull(reg.getBody()).accessToken();
    }

    private HttpHeaders bearerHeaders() {
        HttpHeaders h = new HttpHeaders();
        h.setContentType(MediaType.APPLICATION_JSON);
        h.setBearerAuth(userToken);
        return h;
    }

    private String generateValidCode(String secret) {
        try {
            DefaultCodeGenerator generator = new DefaultCodeGenerator();
            TimeProvider timeProvider = new SystemTimeProvider();
            long currentBucket = Math.floorDiv(timeProvider.getTime(), 30);
            return generator.generate(secret, currentBucket);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to generate TOTP code", e);
        }
    }

    @Test
    @Order(1)
    void setup_returnsSecretAndQrUrl() {
        ResponseEntity<TotpSetupResponse> res = restTemplate.exchange(
                "/api/auth/2fa/setup",
                HttpMethod.POST,
                new HttpEntity<>(bearerHeaders()),
                TotpSetupResponse.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(res.getBody()).isNotNull();
        assertThat(res.getBody().secret()).isNotBlank();
        assertThat(res.getBody().qrUrl()).startsWith("otpauth://totp/");
        totpSecret = res.getBody().secret();
    }

    @Test
    @Order(2)
    void enable_withInvalidCode_returns400() {
        ResponseEntity<String> res = restTemplate.exchange(
                "/api/auth/2fa/enable",
                HttpMethod.POST,
                new HttpEntity<>(new TotpCodeRequest("000000"), bearerHeaders()),
                String.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    @Order(3)
    void enable_withValidCode_succeeds() {
        String validCode = generateValidCode(totpSecret);

        ResponseEntity<Void> res = restTemplate.exchange(
                "/api/auth/2fa/enable",
                HttpMethod.POST,
                new HttpEntity<>(new TotpCodeRequest(validCode), bearerHeaders()),
                Void.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    }

    @Test
    @Order(4)
    void login_with2FAEnabled_returnsChallenge() {
        ResponseEntity<AuthResponse> res = restTemplate.postForEntity(
                "/api/auth/login",
                new LoginRequest(username, password),
                AuthResponse.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(res.getBody()).isNotNull();
        assertThat(res.getBody().twoFactorRequired()).isTrue();
        assertThat(res.getBody().twoFactorToken()).isNotBlank();
        assertThat(res.getBody().accessToken()).isNull();
    }

    @Test
    @Order(5)
    void verify2FA_withValidCode_returnsTokens() {
        ResponseEntity<AuthResponse> loginRes = restTemplate.postForEntity(
                "/api/auth/login",
                new LoginRequest(username, password),
                AuthResponse.class);
        String challengeToken = Objects.requireNonNull(loginRes.getBody()).twoFactorToken();
        String validCode = generateValidCode(totpSecret);

        ResponseEntity<AuthResponse> res = restTemplate.postForEntity(
                "/api/auth/2fa/verify",
                new TwoFactorVerifyRequest(challengeToken, validCode),
                AuthResponse.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(res.getBody()).isNotNull();
        assertThat(res.getBody().accessToken()).isNotBlank();
        assertThat(res.getBody().username()).isEqualTo(username);
    }

    @Test
    @Order(6)
    void verify2FA_withInvalidCode_returns401() {
        ResponseEntity<AuthResponse> loginRes = restTemplate.postForEntity(
                "/api/auth/login",
                new LoginRequest(username, password),
                AuthResponse.class);
        String challengeToken = Objects.requireNonNull(loginRes.getBody()).twoFactorToken();

        ResponseEntity<String> res = restTemplate.postForEntity(
                "/api/auth/2fa/verify",
                new TwoFactorVerifyRequest(challengeToken, "000000"),
                String.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @Order(7)
    void disable_withValidCode_succeedsAndLoginWorksNormally() {
        String validCode = generateValidCode(totpSecret);

        ResponseEntity<Void> disableRes = restTemplate.exchange(
                "/api/auth/2fa/disable",
                HttpMethod.POST,
                new HttpEntity<>(new TotpCodeRequest(validCode), bearerHeaders()),
                Void.class);
        assertThat(disableRes.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        ResponseEntity<AuthResponse> loginRes = restTemplate.postForEntity(
                "/api/auth/login",
                new LoginRequest(username, password),
                AuthResponse.class);
        assertThat(loginRes.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(Objects.requireNonNull(loginRes.getBody()).accessToken()).isNotBlank();
        assertThat(loginRes.getBody().twoFactorRequired()).isFalse();
    }
}
