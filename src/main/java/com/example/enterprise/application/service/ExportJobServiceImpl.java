package com.example.enterprise.application.service;

import com.example.enterprise.application.port.ExportJobService;
import com.example.enterprise.domain.job.ExportJob;
import com.example.enterprise.domain.port.ExportJobRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ExportJobServiceImpl implements ExportJobService {

    private final ExportJobRepository exportJobRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional
    public ExportJob submitExport(String requestedBy) {
        UUID jobId = UUID.randomUUID();
        ExportJob job = ExportJob.pending(jobId, "PRODUCT_CSV_EXPORT", requestedBy, null);
        ExportJob saved = exportJobRepository.save(job);
        eventPublisher.publishEvent(new ExportJobSubmittedEvent(saved.id()));
        log.info("Export job submitted: id={}, requestedBy={}", jobId, requestedBy);
        return saved;
    }

    @Override
    public Optional<ExportJob> getJob(UUID id, String requestedBy) {
        return exportJobRepository.findById(id)
                .filter(job -> job.requestedBy().equals(requestedBy));
    }

    @Override
    public List<ExportJob> listJobs(String requestedBy) {
        return exportJobRepository.findByRequestedBy(requestedBy);
    }

    public record ExportJobSubmittedEvent(UUID jobId) {}
}
