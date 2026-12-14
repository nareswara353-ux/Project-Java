package com.example.enterprise.interfaces.rest.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CategoryCreateRequest(
        @NotBlank(message = "Name is required")
        @Size(max = 100)
        String name,

        UUID parentId,

        @Size(max = 500)
        String description,

        @Min(0)
        Integer sortOrder
) {}
