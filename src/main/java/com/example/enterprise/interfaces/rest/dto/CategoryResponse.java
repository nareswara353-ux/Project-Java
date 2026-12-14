package com.example.enterprise.interfaces.rest.dto;

import com.example.enterprise.domain.category.Category;

import java.time.Instant;
import java.util.UUID;

public record CategoryResponse(
        UUID id,
        String name,
        String slug,
        UUID parentId,
        String description,
        int sortOrder,
        Instant createdAt,
        Instant updatedAt
) {
    public static CategoryResponse from(Category c) {
        return new CategoryResponse(
                c.id(), c.name(), c.slug(), c.parentId(), c.description(),
                c.sortOrder(), c.createdAt(), c.updatedAt()
        );
    }
}
