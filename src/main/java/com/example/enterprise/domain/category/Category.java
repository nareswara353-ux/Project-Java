package com.example.enterprise.domain.category;

import java.time.Instant;
import java.util.UUID;

public record Category(
        UUID id,
        String name,
        String slug,
        UUID parentId,
        String description,
        int sortOrder,
        Instant createdAt,
        Instant updatedAt
) {
    public Category {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Category name cannot be blank");
        }
        if (name.length() > 100) {
            throw new IllegalArgumentException("Category name too long (max 100)");
        }
        if (slug == null || slug.isBlank()) {
            throw new IllegalArgumentException("Category slug cannot be blank");
        }
        if (parentId != null && parentId.equals(id)) {
            throw new IllegalArgumentException("Category cannot be its own parent");
        }
    }

    public Category withParent(UUID newParentId) {
        if (newParentId != null && newParentId.equals(id)) {
            throw new IllegalArgumentException("Category cannot be its own parent");
        }
        return new Category(id, name, slug, newParentId, description, sortOrder, createdAt, Instant.now());
    }

    public Category withDetails(String newName, String newSlug, String newDescription, int newSortOrder) {
        return new Category(id, newName, newSlug, parentId, newDescription, newSortOrder, createdAt, Instant.now());
    }
}
