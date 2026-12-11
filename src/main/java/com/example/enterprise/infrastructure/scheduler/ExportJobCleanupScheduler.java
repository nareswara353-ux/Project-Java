package com.example.enterprise.infrastructure.scheduler;

import com.example.enterprise.domain.port.ExportJobRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Component
@RequiredArgsConstructor
@Slf4j
public class ExportJobCleanupScheduler {

    private final ExportJobRepository exportJobRepository;

    @Scheduled(cron = "0 30 3 * * ?")
    @SchedulerLock(name = "exportJobCleanup", lockAtMostFor = "PT5M", lockAtLeastFor = "PT30S")
    @Transactional
    public void cleanup() {
        Instant cutoff = Instant.now().minus(7, ChronoUnit.DAYS);
        long deleted = exportJobRepository.deleteByCreatedAtBefore(cutoff);
        log.info("Export job cleanup: {} entries older than 7 days removed", deleted);
    }
}
