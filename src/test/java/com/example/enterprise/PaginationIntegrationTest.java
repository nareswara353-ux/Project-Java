package com.example.enterprise;

import com.example.enterprise.interfaces.rest.dto.AuthResponse;
import com.example.enterprise.interfaces.rest.dto.LoginRequest;
import com.example.enterprise.interfaces.rest.dto.ProductBulkRequest;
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

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class PaginationIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    private String adminToken;

    @BeforeAll
    void setUp() {
        ResponseEntity<AuthResponse> res = restTemplate.postForEntity(
                "/api/auth/login",
                new LoginRequest("admin", "admin123"),
                AuthResponse.class);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        adminToken = Objects.requireNonNull(res.getBody()).accessToken();

        String prefix = "PageTest-" + UUID.randomUUID() + "-";
        List<ProductRequest> items = IntStream.range(0, 15)
                .mapToObj(i -> new ProductRequest(prefix + String.format("%02d", i), 10.0 + i, i))
                .toList();
        restTemplate.exchange(
                "/api/products/bulk",
                HttpMethod.POST,
                new HttpEntity<>(new ProductBulkRequest(items), authHeaders()),
                String.class);
    }

    private HttpHeaders authHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(adminToken);
        return headers;
    }

    @Test
    void getAllProducts_defaultPagination_ShouldReturnPaged() {
        ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                "/api/products",
                HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                new ParameterizedTypeReference<>() {});

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody()).containsKey("content");
        assertThat(response.getBody()).containsKey("page");
        assertThat(response.getBody()).containsKey("totalElements");
        assertThat(response.getBody()).containsKey("first");
        assertThat(response.getBody()).containsKey("last");
        assertThat(response.getBody().get("page")).isEqualTo(0);
    }

    @Test
    void getAllProducts_withCustomPageSize_ShouldRespectSize() {
        ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                "/api/products?page=0&size=5",
                HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                new ParameterizedTypeReference<>() {});

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        List<?> content = (List<?>) response.getBody().get("content");
        assertThat(content).hasSize(5);
        assertThat(response.getBody().get("size")).isEqualTo(5);
    }

    @Test
    void getAllProducts_withSort_ShouldOrderCorrectly() {
        ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                "/api/products?page=0&size=5&sortBy=price&direction=DESC",
                HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                new ParameterizedTypeReference<>() {});

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        List<?> content = (List<?>) Objects.requireNonNull(response.getBody()).get("content");
        assertThat(content).hasSize(5);

        List<Double> prices = content.stream()
                .map(o -> {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> m = (Map<String, Object>) o;
                    return ((Number) m.get("price")).doubleValue();
                })
                .toList();

        assertThat(prices).isSortedAccordingTo((a, b) -> Double.compare(b, a));
    }

    @Test
    void getAllProducts_withSizeOver100_ShouldClampTo100() {
        ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                "/api/products?page=0&size=9999",
                HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                new ParameterizedTypeReference<>() {});

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(Objects.requireNonNull(response.getBody()).get("size")).isEqualTo(100);
    }

    @Test
    void getAllProducts_withNegativePage_ShouldClampToZero() {
        ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                "/api/products?page=-5&size=10",
                HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                new ParameterizedTypeReference<>() {});

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(Objects.requireNonNull(response.getBody()).get("page")).isEqualTo(0);
    }
}
