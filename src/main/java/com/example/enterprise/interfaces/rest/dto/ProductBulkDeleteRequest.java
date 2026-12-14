package com.example.enterprise.interfaces.rest.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record ProductBulkDeleteRequest(
        @NotEmpty(message = "IDs cannot be empty")
        @Size(max = 100, message = "Cannot exceed 100 IDs")
        List<UUID> ids
) {}
