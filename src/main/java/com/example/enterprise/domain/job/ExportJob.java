package com.example.enterprise.domain.job;

import java.time.Instant;
import java.util.UUID;

public record ExportJob(
        UUID id,
        String jobType,
        JobStatus status,
        String requestedBy,
        String parameters,
        String filePath,
        Long fileSizeBytes,
        Long totalRows,
        String errorMessage,
        Instant createdAt,
        Instant startedAt,
        Instant completedAt
) {
    public enum JobStatus {
        PENDING, RUNNING, COMPLETED, FAILED
    }

    public static ExportJob pending(UUID id, String type, String requestedBy, String parameters) {
        return new ExportJob(
                id, type, JobStatus.PENDING, requestedBy, parameters,
                null, null, null, null, Instant.now(), null, null);
    }

    public ExportJob running() {
        return new ExportJob(id, jobType, JobStatus.RUNNING, requestedBy, parameters,
                filePath, fileSizeBytes, totalRows, errorMessage, createdAt, Instant.now(), completedAt);
    }

    public ExportJob completed(String filePath, long sizeBytes, long rows) {
        Instant now = Instant.now();
        return new ExportJob(id, jobType, JobStatus.COMPLETED, requestedBy, parameters,
                filePath, sizeBytes, rows, null, createdAt, startedAt, now);
    }

    public ExportJob failed(String error) {
        Instant now = Instant.now();
        return new ExportJob(id, jobType, JobStatus.FAILED, requestedBy, parameters,
                null, null, null, error, createdAt, startedAt, now);
    }

    public boolean isTerminal() {
        return status == JobStatus.COMPLETED || status == JobStatus.FAILED;
    }
}
