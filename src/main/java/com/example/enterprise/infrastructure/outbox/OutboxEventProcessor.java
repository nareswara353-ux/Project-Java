package com.example.enterprise.infrastructure.outbox;

import com.example.enterprise.domain.event.ProductEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class OutboxEventProcessor {

    private static final int MAX_RETRIES = 3;

    private final OutboxEventJpaRepository repository;
    private final ApplicationEventPublisher eventPublisher;
    private final ObjectMapper objectMapper;

    @Scheduled(fixedDelay = 10_000, initialDelay = 5_000)
    @SchedulerLock(name = "outboxEventProcessor", lockAtMostFor = "PT30S", lockAtLeastFor = "PT5S")
    @Transactional
    public void processPendingEvents() {
        List<OutboxEventEntity> pending =
                repository.findTop100ByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING);

        if (pending.isEmpty()) {
            return;
        }

        log.debug("Outbox processor: {} pending events", pending.size());

        for (OutboxEventEntity entity : pending) {
            try {
                Class<?> clazz = Class.forName(entity.getEventType());
                Object event = objectMapper.readValue(entity.getPayload(), clazz);
                eventPublisher.publishEvent(event);

                entity.setStatus(OutboxStatus.DELIVERED);
                entity.setProcessedAt(Instant.now());
                entity.setErrorMessage(null);
                log.debug("Outbox delivered {} for aggregate {}",
                        entity.getEventType(), entity.getAggregateId());
            } catch (Exception e) {
                entity.setRetryCount(entity.getRetryCount() + 1);
                entity.setErrorMessage(e.getClass().getSimpleName() + ": " + e.getMessage());

                if (entity.getRetryCount() >= MAX_RETRIES) {
                    entity.setStatus(OutboxStatus.DEAD_LETTER);
                    log.error("Outbox DEAD_LETTER after {} retries: {} for aggregate {}",
                            entity.getRetryCount(), entity.getEventType(), entity.getAggregateId());
                } else {
                    log.warn("Outbox retry {}/{}: {} - {}",
                            entity.getRetryCount(), MAX_RETRIES,
                            entity.getEventType(), e.getMessage());
                }
            }
            repository.save(entity);
        }
    }

    public long pendingCount() {
        return repository.countByStatus(OutboxStatus.PENDING);
    }

    public long deadLetterCount() {
        return repository.countByStatus(OutboxStatus.DEAD_LETTER);
    }
}
