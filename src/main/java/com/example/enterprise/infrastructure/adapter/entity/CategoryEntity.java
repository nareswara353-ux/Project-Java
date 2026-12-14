package com.example.enterprise.infrastructure.adapter.entity;

import com.example.enterprise.domain.category.Category;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "categories")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CategoryEntity {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 120, unique = true)
    private String slug;

    @Column(name = "parent_id")
    private UUID parentId;

    @Column(length = 500)
    private String description;

    @Column(name = "sort_order", nullable = false)
    @Builder.Default
    private int sortOrder = 0;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    public static CategoryEntity fromDomain(Category c) {
        return CategoryEntity.builder()
                .id(c.id())
                .name(c.name())
                .slug(c.slug())
                .parentId(c.parentId())
                .description(c.description())
                .sortOrder(c.sortOrder())
                .createdAt(c.createdAt())
                .updatedAt(c.updatedAt())
                .build();
    }

    public Category toDomain() {
        return new Category(id, name, slug, parentId, description, sortOrder, createdAt, updatedAt);
    }
}
