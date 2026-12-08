package com.example.enterprise.interfaces.rest;

import com.example.enterprise.domain.user.Role;
import com.example.enterprise.infrastructure.adapter.AuditLogJpaRepository;
import com.example.enterprise.infrastructure.adapter.JpaProductRepository;
import com.example.enterprise.infrastructure.adapter.JpaUserRepository;
import com.example.enterprise.infrastructure.outbox.OutboxEventJpaRepository;
import com.example.enterprise.infrastructure.outbox.OutboxStatus;
import com.example.enterprise.infrastructure.webhook.JpaWebhookRepository;
import com.example.enterprise.interfaces.rest.dto.AdminStatsResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping({"/api/admin/stats", "/api/v1/admin/stats"})
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminStatsController {

    private final JpaProductRepository productRepository;
    private final JpaUserRepository userRepository;
    private final JpaWebhookRepository webhookRepository;
    private final OutboxEventJpaRepository outboxRepository;
    private final AuditLogJpaRepository auditLogRepository;

    @GetMapping
    public ResponseEntity<AdminStatsResponse> getStats() {
        long activeWebhooks = webhookRepository.findByActiveTrue().size();

        AdminStatsResponse stats = new AdminStatsResponse(
                productRepository.countByDeletedFalse(),
                userRepository.count(),
                userRepository.countByRolesContains(Role.ADMIN),
                activeWebhooks,
                outboxRepository.countByStatus(OutboxStatus.PENDING),
                outboxRepository.countByStatus(OutboxStatus.DEAD_LETTER),
                auditLogRepository.count(),
                Instant.now()
        );
        return ResponseEntity.ok(stats);
    }
}
