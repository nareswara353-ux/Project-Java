package com.example.enterprise;

import com.example.enterprise.interfaces.rest.dto.AuthResponse;
import com.example.enterprise.interfaces.rest.dto.LoginRequest;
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

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class GraphQLIntegrationTest {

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

    private HttpHeaders graphqlHeaders() {
        HttpHeaders h = new HttpHeaders();
        h.setContentType(MediaType.APPLICATION_JSON);
        h.setBearerAuth(adminToken);
        return h;
    }

    private ResponseEntity<Map> post(String query, Map<String, Object> variables) {
        Map<String, Object> body = variables != null
                ? Map.of("query", query, "variables", variables)
                : Map.of("query", query);
        return restTemplate.exchange(
                "/api/graphql",
                HttpMethod.POST,
                new HttpEntity<>(body, graphqlHeaders()),
                Map.class);
    }

    @Test
    void productsQuery_shouldReturnPaged() {
        ResponseEntity<Map> res = post(
                "{ products(page: 0, size: 5) { content { id name price stock available } totalElements page size } }",
                null);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(res.getBody()).isNotNull();
        assertThat(res.getBody().get("errors")).isNull();
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) res.getBody().get("data");
        assertThat(data).containsKey("products");
    }

    @Test
    void createProductMutation_shouldWork() {
        String mutation = """
                mutation CreateProduct($input: ProductInput!) {
                    createProduct(input: $input) { id name price stock available }
                }
                """;
        Map<String, Object> variables = Map.of("input", Map.of(
                "name", "GraphQL-Product-" + UUID.randomUUID(),
                "price", 99.99,
                "stock", 5
        ));

        ResponseEntity<Map> res = post(mutation, variables);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(res.getBody()).isNotNull();
        assertThat(res.getBody().get("errors")).isNull();
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) res.getBody().get("data");
        @SuppressWarnings("unchecked")
        Map<String, Object> created = (Map<String, Object>) data.get("createProduct");
        assertThat(created.get("name")).toString().startsWith("GraphQL-Product-");
        assertThat(created.get("available")).isEqualTo(true);
    }

    @Test
    void adjustStockMutation_shouldUpdateStock() {
        String createMutation = """
                mutation($input: ProductInput!) {
                    createProduct(input: $input) { id }
                }
                """;
        Map<String, Object> createVars = Map.of("input", Map.of(
                "name", "GQL-Adjust-" + UUID.randomUUID(),
                "price", 10.0,
                "stock", 3
        ));
        ResponseEntity<Map> createdRes = post(createMutation, createVars);
        @SuppressWarnings("unchecked")
        Map<String, Object> createdData = (Map<String, Object>) createdRes.getBody().get("data");
        @SuppressWarnings("unchecked")
        Map<String, Object> createdProduct = (Map<String, Object>) createdData.get("createProduct");
        String id = (String) createdProduct.get("id");

        String adjustMutation = """
                mutation($id: ID!, $delta: Int!) {
                    adjustStock(id: $id, delta: $delta) { id stock }
                }
                """;
        ResponseEntity<Map> res = post(adjustMutation, Map.of("id", id, "delta", 7));

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) res.getBody().get("data");
        @SuppressWarnings("unchecked")
        Map<String, Object> adjusted = (Map<String, Object>) data.get("adjustStock");
        assertThat(adjusted.get("stock")).isEqualTo(10);
    }

    @Test
    void countProductsQuery_shouldReturnInt() {
        ResponseEntity<Map> res = post("{ countProducts }", null);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) res.getBody().get("data");
        assertThat(data.get("countProducts")).isInstanceOf(Number.class);
    }

    @Test
    void graphqlQuery_unauthenticated_shouldReturn401() {
        Map<String, Object> body = Map.of("query", "{ countProducts }");

        ResponseEntity<String> res = restTemplate.exchange(
                "/api/graphql",
                HttpMethod.POST,
                new HttpEntity<>(body, Map.of("Content-Type", "application/json")),
                String.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void productQuery_withInvalidUuid_shouldReturnErrorInBody() {
        ResponseEntity<Map> res = post("{ product(id: \"not-a-uuid\") { id name } }", null);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(res.getBody()).isNotNull();
        assertThat(res.getBody().get("errors")).isNotNull();
    }
}
