package com.example.enterprise.interfaces.rest.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record ProductBulkUpdateRequest(
        @NotEmpty(message = "Updates cannot be empty")
        @Size(max = 100, message = "Cannot exceed 100 updates")
        @Valid
        List<Item> updates
) {
    public record Item(
            @NotNull(message = "ID is required")
            UUID id,

            @NotNull(message = "Name is required")
            @Size(min = 1, max = 100, message = "Name must be 1-100 chars")
            String name,

            @Positive(message = "Price must be > 0")
            double price,

            @PositiveOrZero(message = "Stock must be >= 0")
            int stock
    ) {}
}
