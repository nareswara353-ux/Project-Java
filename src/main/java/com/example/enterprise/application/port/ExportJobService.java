package com.example.enterprise.application.port;

import com.example.enterprise.domain.job.ExportJob;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExportJobService {
    ExportJob submitExport(String requestedBy);
    Optional<ExportJob> getJob(UUID id, String requestedBy);
    List<ExportJob> listJobs(String requestedBy);
}
