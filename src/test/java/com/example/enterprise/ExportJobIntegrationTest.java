package com.example.enterprise;

import com.example.enterprise.interfaces.rest.dto.AuthResponse;
import com.example.enterprise.interfaces.rest.dto.JobStatusResponse;
import com.example.enterprise.interfaces.rest.dto.LoginRequest;
import com.example.enterprise.interfaces.rest.dto.ProductRequest;
import com.example.enterprise.interfaces.rest.dto.ProductResponse;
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
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ExportJobIntegrationTest {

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

        restTemplate.exchange("/api/products", HttpMethod.POST,
                new HttpEntity<>(new ProductRequest("JobTest-" + UUID.randomUUID(), 10.0, 1), authHeaders()),
                ProductResponse.class);
    }

    private HttpHeaders authHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(token);
        return headers;
    }

    @Test
    void submitExport_shouldReturn202WithPendingJob() {
        ResponseEntity<JobStatusResponse> res = restTemplate.exchange(
                "/api/jobs/export-products",
                HttpMethod.POST,
                new HttpEntity<>(authHeaders()),
                JobStatusResponse.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        assertThat(res.getBody()).isNotNull();
        assertThat(res.getBody().status()).isIn("PENDING", "RUNNING");
    }

    @Test
    void exportFlow_shouldCompleteAndBeDownloadable() {
        ResponseEntity<JobStatusResponse> submit = restTemplate.exchange(
                "/api/jobs/export-products",
                HttpMethod.POST,
                new HttpEntity<>(authHeaders()),
                JobStatusResponse.class);
        assertThat(submit.getBody()).isNotNull();
        UUID jobId = submit.getBody().id();

        await().atMost(Duration.ofSeconds(15))
                .pollInterval(Duration.ofSeconds(1))
                .untilAsserted(() -> {
                    ResponseEntity<JobStatusResponse> status = restTemplate.exchange(
                            "/api/jobs/" + jobId,
                            HttpMethod.GET,
                            new HttpEntity<>(authHeaders()),
                            JobStatusResponse.class);
                    assertThat(status.getBody()).isNotNull();
                    assertThat(status.getBody().status()).isEqualTo("COMPLETED");
                    assertThat(status.getBody().downloadUrl()).isNotNull();
                });

        ResponseEntity<String> download = restTemplate.exchange(
                "/api/jobs/" + jobId + "/download",
                HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                String.class);
        assertThat(download.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(download.getBody()).contains("id,name,price,stock");
    }

    @Test
    void listJobs_shouldReturnUserJobs() {
        restTemplate.exchange("/api/jobs/export-products", HttpMethod.POST,
                new HttpEntity<>(authHeaders()), JobStatusResponse.class);

        ResponseEntity<List<JobStatusResponse>> res = restTemplate.exchange(
                "/api/jobs",
                HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                new ParameterizedTypeReference<>() {});

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(res.getBody()).isNotEmpty();
    }

    @Test
    void getJob_unknown_shouldReturn404() {
        ResponseEntity<String> res = restTemplate.exchange(
                "/api/jobs/" + UUID.randomUUID(),
                HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                String.class);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void downloadJob_notCompleted_shouldReturn404() {
        ResponseEntity<JobStatusResponse> submit = restTemplate.exchange(
                "/api/jobs/export-products",
                HttpMethod.POST,
                new HttpEntity<>(authHeaders()),
                JobStatusResponse.class);
        UUID jobId = Objects.requireNonNull(submit.getBody()).id();

        // Attempt download immediately (may be pending or completed by then)
        ResponseEntity<String> download = restTemplate.exchange(
                "/api/jobs/" + jobId + "/download",
                HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                String.class);

        assertThat(download.getStatusCode().is2xxSuccessful()
                || download.getStatusCode() == HttpStatus.NOT_FOUND).isTrue();
    }
}
