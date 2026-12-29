package com.example.enterprise;

import com.example.enterprise.interfaces.rest.dto.LoginRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class RedisRateLimitIntegrationTest {

    @Container
    static final GenericContainer<?> REDIS = new GenericContainer<>(DockerImageName.parse("redis:7-alpine"))
            .withExposedPorts(6379);

    @DynamicPropertySource
    static void registerRedis(DynamicPropertyRegistry registry) {
        registry.add("app.rate-limit.backend", () -> "redis");
        registry.add("spring.data.redis.host", REDIS::getHost);
        registry.add("spring.data.redis.port", () -> REDIS.getMappedPort(6379));
    }

    @Autowired
    private TestRestTemplate restTemplate;

    private ResponseEntity<String> loginFromIp(String ip, String username, String password) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-Forwarded-For", ip);
        return restTemplate.postForEntity(
                "/api/auth/login",
                new HttpEntity<>(new LoginRequest(username, password), headers),
                String.class);
    }

    @Test
    void redisBackend_shouldEnforceLimitSharedAcrossRequests() {
        String uniqueIp = "10.42." + (int) (Math.random() * 255) + "." + (int) (Math.random() * 255);

        for (int i = 1; i <= 5; i++) {
            ResponseEntity<String> res = loginFromIp(uniqueIp, "wrong-" + UUID.randomUUID(), "wrong");
            assertThat(res.getStatusCode()).isNotEqualTo(HttpStatus.TOO_MANY_REQUESTS);
        }

        ResponseEntity<String> sixth = loginFromIp(uniqueIp, "wrong-" + UUID.randomUUID(), "wrong");
        assertThat(sixth.getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
    }

    @Test
    void redisBackend_differentIps_shouldNotShareBucket() {
        String ip1 = "10.43.0." + (int) (Math.random() * 255);
        String ip2 = "10.44.0." + (int) (Math.random() * 255);

        for (int i = 1; i <= 5; i++) {
            loginFromIp(ip1, "wrong", "wrong");
        }
        assertThat(loginFromIp(ip1, "wrong", "wrong").getStatusCode())
                .isEqualTo(HttpStatus.TOO_MANY_REQUESTS);

        assertThat(loginFromIp(ip2, "wrong", "wrong").getStatusCode())
                .isNotEqualTo(HttpStatus.TOO_MANY_REQUESTS);
    }
}
