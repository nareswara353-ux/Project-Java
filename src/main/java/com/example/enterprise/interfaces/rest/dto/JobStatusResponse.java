package com.example.enterprise.interfaces.rest.dto;

import com.example.enterprise.domain.job.ExportJob;

import java.time.Instant;
import java.util.UUID;

public record JobStatusResponse(
        UUID id,
        String jobType,
        String status,
        String requestedBy,
        Long totalRows,
        Long fileSizeBytes,
        String errorMessage,
        Instant createdAt,
        Instant startedAt,
        Instant completedAt,
        String downloadUrl
) {
    public static JobStatusResponse from(ExportJob job) {
        String downloadUrl = job.status() == ExportJob.JobStatus.COMPLETED
                ? "/api/jobs/" + job.id() + "/download"
                : null;
        return new JobStatusResponse(
                job.id(),
                job.jobType(),
                job.status().name(),
                job.requestedBy(),
                job.totalRows(),
                job.fileSizeBytes(),
                job.errorMessage(),
                job.createdAt(),
                job.startedAt(),
                job.completedAt(),
                downloadUrl
        );
    }
}
