package com.example.enterprise.interfaces.rest.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record ApiKeyCreateRequest(
        @NotBlank(message = "Name is required")
        @Size(max = 100)
        String name,

        @NotEmpty(message = "At least one scope is required")
        Set<String> scopes,

        Long ttlHours
) {}
