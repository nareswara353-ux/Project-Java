package com.example.enterprise.infrastructure.scheduler;

import com.example.enterprise.infrastructure.security.JpaTokenBlacklistRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Component
@RequiredArgsConstructor
@Slf4j
public class TokenBlacklistCleanupScheduler {

    private final JpaTokenBlacklistRepository repository;

    @Scheduled(cron = "0 0 4 * * ?")
    @SchedulerLock(name = "tokenBlacklistCleanup", lockAtMostFor = "PT5M", lockAtLeastFor = "PT30S")
    @Transactional
    public void cleanup() {
        long deleted = repository.deleteByExpiresAtBefore(Instant.now());
        log.info("Token blacklist cleanup: {} expired entries removed", deleted);
    }
}
