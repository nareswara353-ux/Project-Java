package com.example.enterprise.interfaces.rest.dto;

import com.example.enterprise.application.port.CategoryService;

import java.util.List;
import java.util.UUID;

public record CategoryTreeNodeResponse(
        UUID id,
        String name,
        String slug,
        String description,
        int sortOrder,
        List<CategoryTreeNodeResponse> children
) {
    public static CategoryTreeNodeResponse from(CategoryService.CategoryNode node) {
        return new CategoryTreeNodeResponse(
                node.category().id(),
                node.category().name(),
                node.category().slug(),
                node.category().description(),
                node.category().sortOrder(),
                node.children().stream().map(CategoryTreeNodeResponse::from).toList()
        );
    }
}
