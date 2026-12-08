package com.example.enterprise.interfaces.rest.dto;

import java.time.Instant;

public record AdminStatsResponse(
        long totalProducts,
        long totalUsers,
        long totalAdmins,
        long activeWebhooks,
        long pendingOutboxEvents,
        long deadLetterOutboxEvents,
        long totalAuditLogs,
        Instant generatedAt
) {}
