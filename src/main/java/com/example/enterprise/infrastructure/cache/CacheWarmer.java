package com.example.enterprise.infrastructure.cache;

import com.example.enterprise.application.port.ProductService;
import com.example.enterprise.domain.Product;
import com.example.enterprise.domain.port.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class CacheWarmer {

    private final ProductRepository productRepository;
    private final ProductService productService;

    @EventListener(ApplicationReadyEvent.class)
    public void warmOnStartup() {
        try {
            WarmResult result = warmAll();
            log.info("Cache warmed on startup: {} products in {}ms", result.warmed(), result.durationMs());
        } catch (Exception e) {
            log.warn("Cache warming on startup failed (continuing): {}", e.getMessage());
        }
    }

    public WarmResult warmAll() {
        long start = System.currentTimeMillis();
        List<Product> products = productRepository.findAll();
        int warmed = 0;
        int failed = 0;

        for (Product product : products) {
            try {
                productService.getProductById(product.id());
                warmed++;
            } catch (Exception e) {
                failed++;
                log.debug("Failed to warm product {}: {}", product.id(), e.getMessage());
            }
        }

        long durationMs = System.currentTimeMillis() - start;
        return new WarmResult(warmed, failed, durationMs);
    }

    public record WarmResult(int warmed, int failed, long durationMs) {}
}
