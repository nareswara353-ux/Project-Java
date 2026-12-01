package com.example.enterprise.infrastructure.outbox;

public enum OutboxStatus {
    PENDING,
    DELIVERED,
    DEAD_LETTER
}
