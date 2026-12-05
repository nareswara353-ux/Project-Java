package com.example.enterprise.interfaces.rest.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record WebhookCreateRequest(
        @NotBlank(message = "URL is required")
        @Pattern(regexp = "^https?://.+", message = "URL must start with http:// or https://")
        @Size(max = 500)
        String url,

        @NotBlank(message = "Secret is required")
        @Size(min = 16, max = 128, message = "Secret must be between 16 and 128 chars")
        String secret,

        @NotBlank(message = "Events is required")
        @Size(max = 500, message = "Events list too long")
        String events,

        @Size(max = 255)
        String description
) {}
