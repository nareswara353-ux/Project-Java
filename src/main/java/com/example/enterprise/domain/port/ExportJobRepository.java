package com.example.enterprise.domain.port;

import com.example.enterprise.domain.job.ExportJob;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExportJobRepository {
    ExportJob save(ExportJob job);
    Optional<ExportJob> findById(UUID id);
    List<ExportJob> findByRequestedBy(String username);
    long deleteByCreatedAtBefore(Instant cutoff);
}
