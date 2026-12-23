package com.example.enterprise.interfaces.rest.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record FeatureFlagUpdateRequest(
        @NotBlank(message = "Name is required")
        @Size(max = 100)
        String name,

        boolean enabled,

        @Min(0) @Max(100)
        int rolloutPercentage,

        @Size(max = 500)
        String description
) {}
