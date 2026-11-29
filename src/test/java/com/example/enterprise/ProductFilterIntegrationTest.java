package com.example.enterprise;

import com.example.enterprise.interfaces.rest.dto.AuthResponse;
import com.example.enterprise.interfaces.rest.dto.LoginRequest;
import com.example.enterprise.interfaces.rest.dto.ProductBulkRequest;
import com.example.enterprise.interfaces.rest.dto.ProductRequest;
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

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ProductFilterIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    private String adminToken;
    private String prefix;

    @BeforeAll
    void setUp() {
        ResponseEntity<AuthResponse> res = restTemplate.postForEntity(
                "/api/auth/login",
                new LoginRequest("admin", "admin123"),
                AuthResponse.class);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        adminToken = Objects.requireNonNull(res.getBody()).accessToken();

        prefix = "FilterTest-" + UUID.randomUUID() + "-";
        List<ProductRequest> items = List.of(
                new ProductRequest(prefix + "Cheap", 10.0, 100),
                new ProductRequest(prefix + "Mid", 500.0, 50),
                new ProductRequest(prefix + "Expensive", 2000.0, 5)
        );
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

    private ResponseEntity<Map<String, Object>> doFilter(String queryParams) {
        return restTemplate.exchange(
                "/api/products/filter?" + queryParams,
                HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                new ParameterizedTypeReference<>() {});
    }

    @Test
    void filterByName_ShouldMatchSubstring() {
        ResponseEntity<Map<String, Object>> response = doFilter("name=" + prefix + "Cheap");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        List<?> content = (List<?>) Objects.requireNonNull(response.getBody()).get("content");
        assertThat(content).hasSize(1);
    }

    @Test
    void filterByPriceRange_ShouldReturnOnlyMatching() {
        ResponseEntity<Map<String, Object>> response = doFilter(
                "name=" + prefix + "&minPrice=100&maxPrice=1000");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        List<?> content = (List<?>) Objects.requireNonNull(response.getBody()).get("content");
        assertThat(content).hasSize(1);
        @SuppressWarnings("unchecked")
        Map<String, Object> item = (Map<String, Object>) content.get(0);
        assertThat(((Number) item.get("price")).doubleValue()).isEqualTo(500.0);
    }

    @Test
    void filterByStockRange_ShouldReturnOnlyMatching() {
        ResponseEntity<Map<String, Object>> response = doFilter(
                "name=" + prefix + "&minStock=10&maxStock=60");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        List<?> content = (List<?>) Objects.requireNonNull(response.getBody()).get("content");
        assertThat(content).hasSize(1);
    }

    @Test
    void filterWithCombinedCriteria_ShouldNarrowResults() {
        ResponseEntity<Map<String, Object>> response = doFilter(
                "name=" + prefix + "&minPrice=100&maxPrice=3000&minStock=1&maxStock=100");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        List<?> content = (List<?>) Objects.requireNonNull(response.getBody()).get("content");
        assertThat(content).hasSize(2);
    }

    @Test
    void filterWithoutCriteria_ShouldReturnAllNonDeleted() {
        ResponseEntity<Map<String, Object>> response = doFilter("name=" + prefix);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        List<?> content = (List<?>) Objects.requireNonNull(response.getBody()).get("content");
        assertThat(content).hasSize(3);
    }

    @Test
    void filterWithNoMatch_ShouldReturnEmptyContent() {
        ResponseEntity<Map<String, Object>> response = doFilter(
                "name=" + prefix + "&minPrice=99999");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        List<?> content = (List<?>) Objects.requireNonNull(response.getBody()).get("content");
        assertThat(content).isEmpty();
        assertThat(response.getBody().get("totalElements")).isEqualTo(0);
    }

    @Test
    void filterWithSortByPriceDesc_ShouldOrderDescending() {
        ResponseEntity<Map<String, Object>> response = doFilter(
                "name=" + prefix + "&sortBy=price&direction=DESC");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        List<?> content = (List<?>) Objects.requireNonNull(response.getBody()).get("content");
        assertThat(content).hasSize(3);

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
    void filterIsCaseInsensitive() {
        ResponseEntity<Map<String, Object>> response = doFilter(
                "name=" + prefix.toUpperCase() + "CHEAP");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        List<?> content = (List<?>) Objects.requireNonNull(response.getBody()).get("content");
        assertThat(content).hasSize(1);
    }
}
