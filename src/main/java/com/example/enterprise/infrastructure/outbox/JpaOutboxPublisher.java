package com.example.enterprise.infrastructure.outbox;

import com.example.enterprise.application.port.OutboxPublisher;
import com.example.enterprise.domain.event.ProductEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class JpaOutboxPublisher implements OutboxPublisher {

    private final OutboxEventJpaRepository repository;
    private final ObjectMapper objectMapper;

    @Override
    public void save(ProductEvent event) {
        try {
            String payload = objectMapper.writeValueAsString(event);
            OutboxEventEntity entity = OutboxEventEntity.builder()
                    .id(UUID.randomUUID())
                    .eventType(event.getClass().getName())
                    .aggregateId(event.productId())
                    .payload(payload)
                    .status(OutboxStatus.PENDING)
                    .createdAt(Instant.now())
                    .build();
            repository.save(entity);
            log.debug("Outbox saved {} for product {}", event.getClass().getSimpleName(), event.productId());
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize outbox event", e);
        }
    }
}
