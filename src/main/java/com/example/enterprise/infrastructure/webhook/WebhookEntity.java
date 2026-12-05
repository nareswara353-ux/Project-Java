package com.example.enterprise.infrastructure.webhook;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "webhooks")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WebhookEntity {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @Column(nullable = false, length = 500)
    private String url;

    @Column(nullable = false, length = 128)
    private String secret;

    @Column(nullable = false, length = 500)
    private String events;

    @Column(nullable = false)
    @Builder.Default
    private boolean active = true;

    @Column(length = 255)
    private String description;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    public boolean subscribesTo(String eventType) {
        if ("*".equals(events)) {
            return true;
        }
        for (String e : events.split(",")) {
            if (e.trim().equalsIgnoreCase(eventType)) {
                return true;
            }
        }
        return false;
    }
}
