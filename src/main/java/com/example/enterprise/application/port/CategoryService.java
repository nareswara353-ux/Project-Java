package com.example.enterprise.application.port;

import com.example.enterprise.domain.category.Category;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface CategoryService {

    record CreateCommand(String name, UUID parentId, String description, int sortOrder) {}
    record UpdateCommand(String name, String description, int sortOrder) {}
    record CategoryNode(Category category, List<CategoryNode> children) {}

    Category create(CreateCommand command);
    Category update(UUID id, UpdateCommand command);
    Category move(UUID id, UUID newParentId);
    Category getById(UUID id);
    List<Category> listAll();
    List<CategoryNode> buildTree();
    void delete(UUID id);
}
