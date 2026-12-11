package com.example.enterprise.infrastructure.adapter.entity;

import com.example.enterprise.domain.job.ExportJob;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "export_jobs")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExportJobEntity {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @Column(name = "job_type", nullable = false, length = 50)
    private String jobType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ExportJob.JobStatus status;

    @Column(name = "requested_by", nullable = false, length = 100)
    private String requestedBy;

    @Column(columnDefinition = "TEXT")
    private String parameters;

    @Column(name = "file_path", length = 500)
    private String filePath;

    @Column(name = "file_size_bytes")
    private Long fileSizeBytes;

    @Column(name = "total_rows")
    private Long totalRows;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    public static ExportJobEntity fromDomain(ExportJob job) {
        return ExportJobEntity.builder()
                .id(job.id())
                .jobType(job.jobType())
                .status(job.status())
                .requestedBy(job.requestedBy())
                .parameters(job.parameters())
                .filePath(job.filePath())
                .fileSizeBytes(job.fileSizeBytes())
                .totalRows(job.totalRows())
                .errorMessage(job.errorMessage())
                .createdAt(job.createdAt())
                .startedAt(job.startedAt())
                .completedAt(job.completedAt())
                .build();
    }

    public ExportJob toDomain() {
        return new ExportJob(
                id, jobType, status, requestedBy, parameters,
                filePath, fileSizeBytes, totalRows, errorMessage,
                createdAt, startedAt, completedAt
        );
    }
}
