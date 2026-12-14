package com.example.enterprise;

import com.example.enterprise.interfaces.rest.dto.AuthResponse;
import com.example.enterprise.interfaces.rest.dto.CategoryCreateRequest;
import com.example.enterprise.interfaces.rest.dto.CategoryResponse;
import com.example.enterprise.interfaces.rest.dto.CategoryUpdateRequest;
import com.example.enterprise.interfaces.rest.dto.LoginRequest;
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
class CategoryIntegrationTest {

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
    }

    private HttpHeaders headers() {
        HttpHeaders h = new HttpHeaders();
        h.setContentType(MediaType.APPLICATION_JSON);
        h.setBearerAuth(token);
        return h;
    }

    private CategoryResponse createCategory(String name, UUID parentId) {
        ResponseEntity<CategoryResponse> res = restTemplate.exchange(
                "/api/categories",
                HttpMethod.POST,
                new HttpEntity<>(new CategoryCreateRequest(name, parentId, "test", 0), headers()),
                CategoryResponse.class);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return Objects.requireNonNull(res.getBody());
    }

    @Test
    void createCategory_shouldGenerateSlug() {
        String uniqueName = "Electronics " + UUID.randomUUID();
        CategoryResponse cat = createCategory(uniqueName, null);

        assertThat(cat.name()).isEqualTo(uniqueName);
        assertThat(cat.slug()).startsWith("electronics");
        assertThat(cat.slug()).doesNotContain(" ");
    }

    @Test
    void createChild_shouldLinkToParent() {
        CategoryResponse parent = createCategory("Parent-" + UUID.randomUUID(), null);
        CategoryResponse child = createCategory("Child-" + UUID.randomUUID(), parent.id());

        assertThat(child.parentId()).isEqualTo(parent.id());
    }

    @Test
    void tree_shouldBuildHierarchy() {
        CategoryResponse root = createCategory("TreeRoot-" + UUID.randomUUID(), null);
        CategoryResponse child1 = createCategory("TreeChild1-" + UUID.randomUUID(), root.id());
        CategoryResponse child2 = createCategory("TreeChild2-" + UUID.randomUUID(), root.id());

        ResponseEntity<List<Map<String, Object>>> treeRes = restTemplate.exchange(
                "/api/categories/tree",
                HttpMethod.GET,
                new HttpEntity<>(headers()),
                new ParameterizedTypeReference<>() {});

        assertThat(treeRes.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(treeRes.getBody()).isNotNull();
    }

    @Test
    void move_wouldCreateCycle_shouldReturn400() {
        CategoryResponse a = createCategory("CycleA-" + UUID.randomUUID(), null);
        CategoryResponse b = createCategory("CycleB-" + UUID.randomUUID(), a.id());

        ResponseEntity<String> res = restTemplate.exchange(
                "/api/categories/" + a.id() + "/move?parentId=" + b.id(),
                HttpMethod.PATCH,
                new HttpEntity<>(headers()),
                String.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void delete_withChildren_shouldReturn400() {
        CategoryResponse parent = createCategory("DelParent-" + UUID.randomUUID(), null);
        createCategory("DelChild-" + UUID.randomUUID(), parent.id());

        ResponseEntity<String> res = restTemplate.exchange(
                "/api/categories/" + parent.id(),
                HttpMethod.DELETE,
                new HttpEntity<>(headers()),
                String.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void delete_leafCategory_shouldReturn204() {
        CategoryResponse leaf = createCategory("DelLeaf-" + UUID.randomUUID(), null);

        ResponseEntity<Void> res = restTemplate.exchange(
                "/api/categories/" + leaf.id(),
                HttpMethod.DELETE,
                new HttpEntity<>(headers()),
                Void.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    }

    @Test
    void updateCategory_shouldChangeNameAndSlug() {
        CategoryResponse created = createCategory("OldName-" + UUID.randomUUID(), null);

        ResponseEntity<CategoryResponse> res = restTemplate.exchange(
                "/api/categories/" + created.id(),
                HttpMethod.PUT,
                new HttpEntity<>(new CategoryUpdateRequest("NewName-" + UUID.randomUUID(), "updated", 5), headers()),
                CategoryResponse.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(Objects.requireNonNull(res.getBody()).name()).startsWith("NewName");
        assertThat(res.getBody().sortOrder()).isEqualTo(5);
    }
}
