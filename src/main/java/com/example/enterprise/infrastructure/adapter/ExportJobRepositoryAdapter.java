package com.example.enterprise.infrastructure.adapter;

import com.example.enterprise.domain.job.ExportJob;
import com.example.enterprise.domain.port.ExportJobRepository;
import com.example.enterprise.infrastructure.adapter.entity.ExportJobEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Repository
@RequiredArgsConstructor
public class ExportJobRepositoryAdapter implements ExportJobRepository {

    private final JpaExportJobRepository jpaExportJobRepository;

    @Override
    public ExportJob save(ExportJob job) {
        ExportJobEntity entity = ExportJobEntity.fromDomain(job);
        return jpaExportJobRepository.save(entity).toDomain();
    }

    @Override
    public Optional<ExportJob> findById(UUID id) {
        return jpaExportJobRepository.findById(id).map(ExportJobEntity::toDomain);
    }

    @Override
    public List<ExportJob> findByRequestedBy(String username) {
        return jpaExportJobRepository.findByRequestedByOrderByCreatedAtDesc(username).stream()
                .map(ExportJobEntity::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public long deleteByCreatedAtBefore(Instant cutoff) {
        return jpaExportJobRepository.deleteByCreatedAtBefore(cutoff);
    }
}
