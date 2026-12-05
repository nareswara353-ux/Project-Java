package com.example.enterprise.interfaces.rest.dto;

import com.example.enterprise.infrastructure.webhook.WebhookEntity;

import java.time.Instant;
import java.util.UUID;

public record WebhookResponse(
        UUID id,
        String url,
        String events,
        boolean active,
        String description,
        Instant createdAt
) {
    public static WebhookResponse from(WebhookEntity entity) {
        return new WebhookResponse(
                entity.getId(),
                entity.getUrl(),
                entity.getEvents(),
                entity.isActive(),
                entity.getDescription(),
                entity.getCreatedAt()
        );
    }
}
