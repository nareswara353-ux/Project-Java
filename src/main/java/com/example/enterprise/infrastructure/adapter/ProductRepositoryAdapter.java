package com.example.enterprise.infrastructure.adapter;

import com.example.enterprise.domain.Product;
import com.example.enterprise.domain.exception.ProductNotFoundException;
import com.example.enterprise.domain.port.PageResult;
import com.example.enterprise.domain.port.ProductFilter;
import com.example.enterprise.infrastructure.adapter.specification.ProductSpecifications;
import org.springframework.data.jpa.domain.Specification;
import com.example.enterprise.domain.port.ProductRepository;
import com.example.enterprise.infrastructure.adapter.entity.ProductEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Repository
@RequiredArgsConstructor
public class ProductRepositoryAdapter implements ProductRepository {

    private static final int MAX_PAGE_SIZE = 100;

    private final JpaProductRepository jpaProductRepository;

    @Override
    public Product save(Product product) {
        ProductEntity entity = ProductEntity.fromDomain(product);
        ProductEntity saved = jpaProductRepository.save(entity);
        return saved.toDomain();
    }

    @Override
    public Optional<Product> findById(UUID id) {
        return jpaProductRepository.findByIdAndDeletedFalse(id)
                .map(ProductEntity::toDomain);
    }

    @Override
    public Optional<Product> findByIdIncludingDeleted(UUID id) {
        return jpaProductRepository.findById(id)
                .map(ProductEntity::toDomain);
    }

    @Override
    public List<Product> findAll() {
        return jpaProductRepository.findByDeletedFalse().stream()
                .map(ProductEntity::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public PageResult<Product> findAll(int page, int size, String sortBy, String direction) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Sort.Direction dir = "ASC".equalsIgnoreCase(direction)
                ? Sort.Direction.ASC
                : Sort.Direction.DESC;
        String safeSortBy = (sortBy == null || sortBy.isBlank()) ? "name" : sortBy;

        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(dir, safeSortBy));

        return PageResultMapper.from(
                jpaProductRepository.findByDeletedFalse(pageable),
                ProductEntity::toDomain
        );
    }


    @Override
    public PageResult<Product> filter(ProductFilter filter, int page, int size, String sortBy, String direction) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Sort.Direction dir = "ASC".equalsIgnoreCase(direction)
                ? Sort.Direction.ASC
                : Sort.Direction.DESC;
        String safeSortBy = (sortBy == null || sortBy.isBlank()) ? "name" : sortBy;

        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(dir, safeSortBy));

        Specification<ProductEntity> spec = ProductSpecifications.isNotDeleted();

        Specification<ProductEntity> nameSpec = ProductSpecifications.nameContains(filter.name());
        if (nameSpec != null) {
            spec = spec.and(nameSpec);
        }
        Specification<ProductEntity> minPriceSpec = ProductSpecifications.priceGreaterOrEqual(filter.minPrice());
        if (minPriceSpec != null) {
            spec = spec.and(minPriceSpec);
        }
        Specification<ProductEntity> maxPriceSpec = ProductSpecifications.priceLessOrEqual(filter.maxPrice());
        if (maxPriceSpec != null) {
            spec = spec.and(maxPriceSpec);
        }
        Specification<ProductEntity> minStockSpec = ProductSpecifications.stockGreaterOrEqual(filter.minStock());
        if (minStockSpec != null) {
            spec = spec.and(minStockSpec);
        }
        Specification<ProductEntity> maxStockSpec = ProductSpecifications.stockLessOrEqual(filter.maxStock());
        if (maxStockSpec != null) {
            spec = spec.and(maxStockSpec);
        }

        return PageResultMapper.from(
                jpaProductRepository.findAll(spec, pageable),
                ProductEntity::toDomain
        );
    }


    @Override
    public List<Product> findFirstPage(int limit) {
        return jpaProductRepository.findFirstPage(PageRequest.of(0, limit)).stream()
                .map(ProductEntity::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<Product> findAfterCursor(String name, UUID id, int limit) {
        return jpaProductRepository.findAfterCursor(name, id, PageRequest.of(0, limit)).stream()
                .map(ProductEntity::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<Product> findByNameContaining(String namePart) {
        if (namePart == null || namePart.isBlank()) {
            return findAll();
        }
        return jpaProductRepository.findByNameContainingIgnoreCaseAndDeletedFalse(namePart).stream()
                .map(ProductEntity::toDomain)
                .collect(Collectors.toList());
    }


    @Override
    public List<Product> fulltextSearch(String query, int limit) {
        if (query == null || query.isBlank()) {
            return List.of();
        }
        int safeLimit = Math.min(Math.max(limit, 1), 100);
        return jpaProductRepository.fulltextSearch(query.trim(), safeLimit).stream()
                .map(ProductEntity::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public long count() {
        return jpaProductRepository.countByDeletedFalse();
    }

    @Override
    public void deleteById(UUID id) {
        ProductEntity entity = jpaProductRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));
        entity.setDeleted(true);
        entity.setDeletedAt(Instant.now());
        jpaProductRepository.save(entity);
    }

    @Override
    public void restoreById(UUID id) {
        ProductEntity entity = jpaProductRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));
        if (!entity.isDeleted()) {
            throw new IllegalStateException("Product is not deleted: " + id);
        }
        entity.setDeleted(false);
        entity.setDeletedAt(null);
        jpaProductRepository.save(entity);
    }

    @Override
    public boolean existsById(UUID id) {
        return jpaProductRepository.findByIdAndDeletedFalse(id).isPresent();
    }
}
