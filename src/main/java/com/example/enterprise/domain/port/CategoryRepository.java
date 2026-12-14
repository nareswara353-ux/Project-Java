package com.example.enterprise.domain.port;

import com.example.enterprise.domain.category.Category;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CategoryRepository {
    Category save(Category category);
    Optional<Category> findById(UUID id);
    Optional<Category> findBySlug(String slug);
    List<Category> findAll();
    List<Category> findByParentId(UUID parentId);
    boolean existsBySlug(String slug);
    void deleteById(UUID id);
    boolean hasChildren(UUID id);
}
