package com.example.enterprise.interfaces.rest;

import com.example.enterprise.application.port.CategoryService;
import com.example.enterprise.interfaces.rest.dto.CategoryCreateRequest;
import com.example.enterprise.interfaces.rest.dto.CategoryResponse;
import com.example.enterprise.interfaces.rest.dto.CategoryTreeNodeResponse;
import com.example.enterprise.interfaces.rest.dto.CategoryUpdateRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping({"/api/categories", "/api/v1/categories"})
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CategoryResponse> create(@Valid @RequestBody CategoryCreateRequest request) {
        var command = new CategoryService.CreateCommand(
                request.name(),
                request.parentId(),
                request.description(),
                request.sortOrder() != null ? request.sortOrder() : 0
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(CategoryResponse.from(categoryService.create(command)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CategoryResponse> update(@PathVariable UUID id,
                                                   @Valid @RequestBody CategoryUpdateRequest request) {
        var command = new CategoryService.UpdateCommand(
                request.name(),
                request.description(),
                request.sortOrder() != null ? request.sortOrder() : 0
        );
        return ResponseEntity.ok(CategoryResponse.from(categoryService.update(id, command)));
    }

    @PatchMapping("/{id}/move")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CategoryResponse> move(@PathVariable UUID id,
                                                 @RequestParam(required = false) UUID parentId) {
        return ResponseEntity.ok(CategoryResponse.from(categoryService.move(id, parentId)));
    }

    @GetMapping
    public ResponseEntity<List<CategoryResponse>> list() {
        return ResponseEntity.ok(categoryService.listAll().stream()
                .map(CategoryResponse::from).toList());
    }

    @GetMapping("/{id}")
    public ResponseEntity<CategoryResponse> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(CategoryResponse.from(categoryService.getById(id)));
    }

    @GetMapping("/tree")
    public ResponseEntity<List<CategoryTreeNodeResponse>> tree() {
        return ResponseEntity.ok(categoryService.buildTree().stream()
                .map(CategoryTreeNodeResponse::from).toList());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        categoryService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
