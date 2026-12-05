package com.example.enterprise.interfaces.rest;

import com.example.enterprise.infrastructure.webhook.JpaWebhookRepository;
import com.example.enterprise.infrastructure.webhook.WebhookEntity;
import com.example.enterprise.interfaces.rest.dto.WebhookCreateRequest;
import com.example.enterprise.interfaces.rest.dto.WebhookResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping({"/api/webhooks", "/api/v1/webhooks"})
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class WebhookController {

    private final JpaWebhookRepository webhookRepository;

    @PostMapping
    public ResponseEntity<WebhookResponse> register(@Valid @RequestBody WebhookCreateRequest request) {
        WebhookEntity entity = WebhookEntity.builder()
                .id(UUID.randomUUID())
                .url(request.url())
                .secret(request.secret())
                .events(request.events())
                .active(true)
                .description(request.description())
                .createdAt(Instant.now())
                .build();
        WebhookEntity saved = webhookRepository.save(entity);
        return ResponseEntity.status(HttpStatus.CREATED).body(WebhookResponse.from(saved));
    }

    @GetMapping
    public ResponseEntity<List<WebhookResponse>> list() {
        List<WebhookResponse> responses = webhookRepository.findAll().stream()
                .map(WebhookResponse::from)
                .toList();
        return ResponseEntity.ok(responses);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deactivate(@PathVariable UUID id) {
        return webhookRepository.findById(id)
                .map(webhook -> {
                    webhook.setActive(false);
                    webhook.setUpdatedAt(Instant.now());
                    webhookRepository.save(webhook);
                    return ResponseEntity.noContent().<Void>build();
                })
                .orElse(ResponseEntity.notFound().build());
    }
}
