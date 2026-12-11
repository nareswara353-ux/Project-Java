package com.example.enterprise.infrastructure.adapter;

import com.example.enterprise.infrastructure.adapter.entity.ExportJobEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface JpaExportJobRepository extends JpaRepository<ExportJobEntity, UUID> {
    List<ExportJobEntity> findByRequestedByOrderByCreatedAtDesc(String requestedBy);
    long deleteByCreatedAtBefore(Instant cutoff);
}
