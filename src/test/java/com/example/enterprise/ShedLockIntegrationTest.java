package com.example.enterprise;

import com.example.enterprise.infrastructure.outbox.OutboxEventJpaRepository;
import com.example.enterprise.infrastructure.outbox.OutboxStatus;
import com.example.enterprise.interfaces.rest.dto.AuthResponse;
import com.example.enterprise.interfaces.rest.dto.LoginRequest;
import com.example.enterprise.interfaces.rest.dto.ProductRequest;
import com.example.enterprise.interfaces.rest.dto.ProductResponse;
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
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Duration;
import java.util.Objects;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ShedLockIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private OutboxEventJpaRepository outboxRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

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
    void shedlockTable_ShouldExist() {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.tables WHERE table_name = 'shedlock'",
                Integer.class);
        assertThat(count).isEqualTo(1);
    }

    @Test
    void outboxProcessor_ShouldRunAndAcquireLock() {
        restTemplate.exchange(
                "/api/products",
                HttpMethod.POST,
                new HttpEntity<>(new ProductRequest("ShedLock-Test-" + UUID.randomUUID(), 10.0, 1), authHeaders()),
                ProductResponse.class);

        await().atMost(Duration.ofSeconds(25))
                .pollInterval(Duration.ofSeconds(1))
                .untilAsserted(() -> {
                    var delivered = outboxRepository.findAll().stream()
                            .filter(e -> e.getStatus() == OutboxStatus.DELIVERED)
                            .count();
                    assertThat(delivered).isGreaterThan(0);
                });

        Integer lockCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM shedlock WHERE name = 'outboxEventProcessor'",
                Integer.class);
        assertThat(lockCount).isEqualTo(1);
    }

    @Test
    void shedlockTable_ShouldContainOutboxProcessorRecord() {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM shedlock WHERE name IN ('outboxEventProcessor', 'auditLogCleanup')",
                Integer.class);
        assertThat(count).isGreaterThanOrEqualTo(1);
    }
}
