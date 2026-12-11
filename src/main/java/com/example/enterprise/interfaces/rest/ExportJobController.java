package com.example.enterprise.interfaces.rest;

import com.example.enterprise.application.port.ExportJobService;
import com.example.enterprise.domain.job.ExportJob;
import com.example.enterprise.interfaces.rest.dto.JobStatusResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping({"/api/jobs", "/api/v1/jobs"})
@RequiredArgsConstructor
public class ExportJobController {

    private final ExportJobService exportJobService;

    @PostMapping("/export-products")
    public ResponseEntity<JobStatusResponse> startExport(Authentication authentication) {
        ExportJob job = exportJobService.submitExport(authentication.getName());
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(JobStatusResponse.from(job));
    }

    @GetMapping("/{id}")
    public ResponseEntity<JobStatusResponse> getJob(@PathVariable UUID id, Authentication authentication) {
        return exportJobService.getJob(id, authentication.getName())
                .map(JobStatusResponse::from)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    public ResponseEntity<List<JobStatusResponse>> listJobs(Authentication authentication) {
        List<JobStatusResponse> responses = exportJobService.listJobs(authentication.getName()).stream()
                .map(JobStatusResponse::from)
                .toList();
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> download(@PathVariable UUID id, Authentication authentication) {
        return exportJobService.getJob(id, authentication.getName())
                .filter(job -> job.status() == ExportJob.JobStatus.COMPLETED)
                .filter(job -> job.filePath() != null && Files.exists(Paths.get(job.filePath())))
                .map(job -> {
                    Resource resource = new FileSystemResource(job.filePath());
                    return ResponseEntity.ok()
                            .contentType(MediaType.APPLICATION_OCTET_STREAM)
                            .header(HttpHeaders.CONTENT_DISPOSITION,
                                    "attachment; filename=\"products-" + id + ".csv\"")
                            .body(resource);
                })
                .orElse(ResponseEntity.notFound().build());
    }
}
