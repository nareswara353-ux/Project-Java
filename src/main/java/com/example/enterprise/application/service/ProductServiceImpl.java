package com.example.enterprise.application.service;

import com.example.enterprise.application.port.EventPublisher;
import com.example.enterprise.application.port.OutboxPublisher;
import com.example.enterprise.application.port.ProductService;
import com.example.enterprise.domain.Product;
import com.example.enterprise.domain.event.ProductEvent;
import com.example.enterprise.domain.exception.ProductNotFoundException;
import com.example.enterprise.domain.port.ProductRepository;
import com.example.enterprise.application.port.MetricsRecorder;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.enterprise.domain.port.Cursor;
import com.example.enterprise.domain.port.CursorPageResult;
import com.example.enterprise.domain.port.PageResult;
import com.example.enterprise.domain.port.ProductFilter;

import java.util.List;
import java.util.UUID;

import static com.example.enterprise.config.CacheConfig.PRODUCTS_CACHE;
import static com.example.enterprise.config.CacheConfig.PRODUCT_SEARCH_CACHE;

@Service
@RequiredArgsConstructor
@Transactional
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final EventPublisher eventPublisher;
    private final OutboxPublisher outboxPublisher;
    private final MetricsRecorder metricsRecorder;

    @Override
    @Caching(evict = {
            @CacheEvict(value = PRODUCTS_CACHE, allEntries = true),
            @CacheEvict(value = PRODUCT_SEARCH_CACHE, allEntries = true)
    })
    public Product createProduct(String name, double price, int stock) {
        UUID id = UUID.randomUUID();
        Product product = new Product(id, name, price, stock);
        Product saved = productRepository.save(product);
        metricsRecorder.recordCreate();
        outboxPublisher.save(new ProductEvent.ProductCreated(saved));
        return saved;
    }


    @Override
    @Caching(evict = {
            @CacheEvict(value = PRODUCTS_CACHE, allEntries = true),
            @CacheEvict(value = PRODUCT_SEARCH_CACHE, allEntries = true)
    })
    public java.util.List<Product> createProductsBulk(java.util.List<CreateCommand> commands) {
        if (commands == null || commands.isEmpty()) {
            throw new IllegalArgumentException("Bulk request cannot be empty");
        }
        if (commands.size() > 100) {
            throw new IllegalArgumentException("Bulk request cannot exceed 100 items");
        }

        java.util.Set<String> seen = new java.util.HashSet<>();
        for (CreateCommand cmd : commands) {
            String lower = cmd.name().toLowerCase();
            if (!seen.add(lower)) {
                throw new IllegalArgumentException("Duplicate product name in batch: " + cmd.name());
            }
        }

        java.util.List<Product> results = new java.util.ArrayList<>(commands.size());
        for (CreateCommand cmd : commands) {
            UUID id = UUID.randomUUID();
            Product product = new Product(id, cmd.name(), cmd.price(), cmd.stock());
            Product saved = productRepository.save(product);
            metricsRecorder.recordCreate();
            outboxPublisher.save(new ProductEvent.ProductCreated(saved));
            results.add(saved);
        }
        return results;
    }

    @Override
    @Caching(evict = {
            @CacheEvict(value = PRODUCTS_CACHE, allEntries = true),
            @CacheEvict(value = PRODUCT_SEARCH_CACHE, allEntries = true)
    })
    public Product updateProduct(UUID id, String name, double price, int stock) {
        Product existing = productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));
        Product updated = new Product(existing.id(), name, price, stock);
        Product saved = productRepository.save(updated);
        metricsRecorder.recordUpdate();
        outboxPublisher.save(new ProductEvent.ProductUpdated(saved, existing));
        return saved;
    }

    @Override
    @Cacheable(value = PRODUCTS_CACHE, key = "#id")
    public Product getProductById(UUID id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));
    }

    @Override
    public List<Product> getAllProducts() {
        return productRepository.findAll();
    }

    @Override
    @Cacheable(value = PRODUCT_SEARCH_CACHE, key = "#namePart == null ? 'ALL' : #namePart.toLowerCase()")
    public List<Product> searchProducts(String namePart) {
        return productRepository.findByNameContaining(namePart);
    }


    @Override
    public PageResult<Product> getAllProducts(int page, int size, String sortBy, String direction) {
        return productRepository.findAll(page, size, sortBy, direction);
    }


    @Override
    public PageResult<Product> filterProducts(ProductFilter filter, int page, int size, String sortBy, String direction) {
        return productRepository.filter(filter, page, size, sortBy, direction);
    }


    @Override
    public CursorPageResult<Product> getProductsCursor(String cursorEncoded, int size) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        int fetchSize = safeSize + 1;

        List<Product> products;
        if (cursorEncoded == null || cursorEncoded.isBlank()) {
            products = productRepository.findFirstPage(fetchSize);
        } else {
            Cursor cursor = Cursor.decode(cursorEncoded);
            products = productRepository.findAfterCursor(cursor.name(), cursor.id(), fetchSize);
        }

        boolean hasMore = products.size() > safeSize;
        List<Product> pageContent = hasMore ? products.subList(0, safeSize) : products;
        String nextCursor = hasMore && !pageContent.isEmpty()
                ? Cursor.of(pageContent.get(pageContent.size() - 1)).encode()
                : null;

        return new CursorPageResult<>(pageContent, nextCursor, hasMore, pageContent.size());
    }


    @Override
    public List<Product> fulltextSearch(String query, int limit) {
        return productRepository.fulltextSearch(query, limit);
    }

    @Override
    public long countProducts() {
        return productRepository.count();
    }

    @Override
    @Caching(evict = {
            @CacheEvict(value = PRODUCTS_CACHE, allEntries = true),
            @CacheEvict(value = PRODUCT_SEARCH_CACHE, allEntries = true)
    })
    public void deleteProduct(UUID id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));
        productRepository.deleteById(id);
        metricsRecorder.recordDelete();
        outboxPublisher.save(new ProductEvent.ProductDeleted(id, product));
    }


    @Override
    @Caching(evict = {
            @CacheEvict(value = PRODUCTS_CACHE, allEntries = true),
            @CacheEvict(value = PRODUCT_SEARCH_CACHE, allEntries = true)
    })
    public Product restoreProduct(UUID id) {
        Product existing = productRepository.findByIdIncludingDeleted(id)
                .orElseThrow(() -> new ProductNotFoundException(id));
        productRepository.restoreById(id);
        return productRepository.findById(id)
                .orElseThrow(() -> new IllegalStateException("Restored product not found: " + id));
    }


    @Override
    @Caching(evict = {
            @CacheEvict(value = PRODUCTS_CACHE, allEntries = true),
            @CacheEvict(value = PRODUCT_SEARCH_CACHE, allEntries = true)
    })
    public java.util.List<BulkUpdateResult> bulkUpdate(java.util.List<BulkUpdateItem> items) {
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("Updates cannot be empty");
        }
        if (items.size() > 100) {
            throw new IllegalArgumentException("Cannot exceed 100 updates");
        }

        java.util.List<BulkUpdateResult> results = new java.util.ArrayList<>(items.size());
        for (BulkUpdateItem item : items) {
            try {
                Product existing = productRepository.findById(item.id())
                        .orElseThrow(() -> new ProductNotFoundException(item.id()));
                Product updated = new Product(existing.id(), item.name(), item.price(), item.stock());
                Product saved = productRepository.save(updated);
                metricsRecorder.recordUpdate();
                outboxPublisher.save(new ProductEvent.ProductUpdated(saved, existing));
                results.add(new BulkUpdateResult(item.id(), true, saved, null));
            } catch (Exception e) {
                results.add(new BulkUpdateResult(item.id(), false, null,
                        e.getClass().getSimpleName() + ": " + e.getMessage()));
            }
        }
        return results;
    }

    @Override
    @Caching(evict = {
            @CacheEvict(value = PRODUCTS_CACHE, allEntries = true),
            @CacheEvict(value = PRODUCT_SEARCH_CACHE, allEntries = true)
    })
    public java.util.List<BulkDeleteResult> bulkDelete(java.util.List<java.util.UUID> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new IllegalArgumentException("IDs cannot be empty");
        }
        if (ids.size() > 100) {
            throw new IllegalArgumentException("Cannot exceed 100 IDs");
        }

        java.util.List<BulkDeleteResult> results = new java.util.ArrayList<>(ids.size());
        for (java.util.UUID id : ids) {
            try {
                Product product = productRepository.findById(id)
                        .orElseThrow(() -> new ProductNotFoundException(id));
                productRepository.deleteById(id);
                metricsRecorder.recordDelete();
                outboxPublisher.save(new ProductEvent.ProductDeleted(id, product));
                results.add(new BulkDeleteResult(id, true, null));
            } catch (Exception e) {
                results.add(new BulkDeleteResult(id, false,
                        e.getClass().getSimpleName() + ": " + e.getMessage()));
            }
        }
        return results;
    }

    @Override
    @Caching(evict = {
            @CacheEvict(value = PRODUCTS_CACHE, allEntries = true),
            @CacheEvict(value = PRODUCT_SEARCH_CACHE, allEntries = true)
    })
    public Product adjustStock(UUID id, int delta) {
        Product product = getProductById(id);
        int oldStock = product.stock();
        int newStock = oldStock + delta;
        if (newStock < 0) {
            throw new IllegalArgumentException("Stock cannot be negative after adjustment");
        }
        Product adjusted = product.withStock(newStock);
        Product saved = productRepository.save(adjusted);
        outboxPublisher.save(new ProductEvent.ProductStockAdjusted(saved, oldStock, newStock));
        return saved;
    }
}
