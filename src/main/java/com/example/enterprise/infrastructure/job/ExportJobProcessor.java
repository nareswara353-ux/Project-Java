package com.example.enterprise.infrastructure.job;

import com.example.enterprise.application.service.ExportJobServiceImpl.ExportJobSubmittedEvent;
import com.example.enterprise.domain.Product;
import com.example.enterprise.domain.job.ExportJob;
import com.example.enterprise.domain.port.ExportJobRepository;
import com.example.enterprise.domain.port.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class ExportJobProcessor {

    private final ExportJobRepository exportJobRepository;
    private final ProductRepository productRepository;

    @Value("${app.export.directory:./exports}")
    private String exportDirectory;

    @Async
    @EventListener
    public void onJobSubmitted(ExportJobSubmittedEvent event) {
        log.info("Processing export job {} on thread {}", event.jobId(), Thread.currentThread());

        ExportJob job = exportJobRepository.findById(event.jobId())
                .orElseThrow(() -> new IllegalStateException("Job disappeared: " + event.jobId()));

        try {
            exportJobRepository.save(job.running());

            Path dir = Paths.get(exportDirectory);
            Files.createDirectories(dir);
            Path file = dir.resolve("products-" + event.jobId() + ".csv");

            List<Product> products = productRepository.findAll();

            try (BufferedWriter writer = Files.newBufferedWriter(file);
                 CSVPrinter printer = new CSVPrinter(writer,
                         CSVFormat.DEFAULT.withHeader("id", "name", "price", "stock"))) {
                for (Product p : products) {
                    printer.printRecord(p.id(), p.name(), p.price(), p.stock());
                }
            }

            long sizeBytes = Files.size(file);
            exportJobRepository.save(job.running().completed(file.toString(), sizeBytes, products.size()));
            log.info("Export job {} completed: {} rows, {} bytes", event.jobId(), products.size(), sizeBytes);

        } catch (IOException e) {
            log.error("Export job {} failed", event.jobId(), e);
            exportJobRepository.save(job.running().failed(e.getClass().getSimpleName() + ": " + e.getMessage()));
        } catch (Exception e) {
            log.error("Export job {} unexpected failure", event.jobId(), e);
            exportJobRepository.save(job.running().failed(e.getMessage()));
        }
    }
}
