package com.example.enterprise;

import com.example.enterprise.infrastructure.adapter.JpaProductRepository;
import com.example.enterprise.interfaces.rest.dto.AuthResponse;
import com.example.enterprise.interfaces.rest.dto.LoginRequest;
import com.example.enterprise.interfaces.rest.dto.ProductRequest;
import com.example.enterprise.interfaces.rest.dto.ProductResponse;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class CursorPaginationIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private JpaProductRepository jpaProductRepository;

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

    @BeforeEach
    void cleanProducts() {
        jpaProductRepository.deleteAll();
    }

    private HttpHeaders headers() {
        HttpHeaders h = new HttpHeaders();
        h.setContentType(MediaType.APPLICATION_JSON);
        h.setBearerAuth(token);
        return h;
    }

    private void createProduct(String name) {
        ResponseEntity<ProductResponse> res = restTemplate.exchange(
                "/api/products",
                HttpMethod.POST,
                new HttpEntity<>(new ProductRequest(name, 10.0, 1), headers()),
                ProductResponse.class);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    private Map<String, Object> getCursorPage(String cursor, int size) {
        String url = "/api/products/cursor?size=" + size;
        if (cursor != null) url += "&cursor=" + cursor;
        ResponseEntity<Map<String, Object>> res = restTemplate.exchange(
                url, HttpMethod.GET, new HttpEntity<>(headers()),
                new ParameterizedTypeReference<>() {});
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        return Objects.requireNonNull(res.getBody());
    }

    @Test
    void cursorPagination_shouldIterateAllProductsInOrder() {
        for (int i = 1; i <= 7; i++) {
            createProduct("Product" + String.format("%02d", i));
        }

        List<String> allNames = new ArrayList<>();
        String cursor = null;
        int pageCount = 0;
        do {
            Map<String, Object> page = getCursorPage(cursor, 3);
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> content = (List<Map<String, Object>>) page.get("content");
            content.forEach(p -> allNames.add((String) p.get("name")));
            cursor = (String) page.get("nextCursor");
            pageCount++;
        } while (cursor != null && pageCount < 10);

        assertThat(allNames).containsExactly(
                "Product01", "Product02", "Product03", "Product04",
                "Product05", "Product06", "Product07");
        assertThat(pageCount).isEqualTo(3);
    }

    @Test
    void cursorPagination_lastPage_shouldHaveNoNextCursor() {
        for (int i = 1; i <= 3; i++) {
            createProduct("LastPage" + String.format("%02d", i));
        }

        Map<String, Object> page = getCursorPage(null, 10);

        assertThat(page.get("hasMore")).isEqualTo(false);
        assertThat(page.get("nextCursor")).isNull();
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> content = (List<Map<String, Object>>) page.get("content");
        assertThat(content).hasSize(3);
    }

    @Test
    void cursorPagination_withInvalidCursor_shouldReturn400() {
        ResponseEntity<String> res = restTemplate.exchange(
                "/api/products/cursor?cursor=not-a-valid-cursor",
                HttpMethod.GET,
                new HttpEntity<>(headers()),
                String.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void cursorPagination_emptyResult_shouldReturnNoCursor() {
        Map<String, Object> page = getCursorPage(null, 20);

        assertThat(page.get("hasMore")).isEqualTo(false);
        assertThat(page.get("nextCursor")).isNull();
        @SuppressWarnings("unchecked")
        List<?> content = (List<?>) page.get("content");
        assertThat(content).isEmpty();
    }

    @Test
    void cursorPagination_sizeClampedToMax100() {
        for (int i = 1; i <= 5; i++) {
            createProduct("SizeClamp" + String.format("%02d", i));
        }

        Map<String, Object> page = getCursorPage(null, 9999);

        assertThat(page.get("size")).isEqualTo(5);
    }
}
