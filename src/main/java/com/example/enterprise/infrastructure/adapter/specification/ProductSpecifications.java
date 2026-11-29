package com.example.enterprise.infrastructure.adapter.specification;

import com.example.enterprise.infrastructure.adapter.entity.ProductEntity;
import org.springframework.data.jpa.domain.Specification;

public final class ProductSpecifications {

    private ProductSpecifications() {}

    public static Specification<ProductEntity> isNotDeleted() {
        return (root, query, cb) -> cb.isFalse(root.get("deleted"));
    }

    public static Specification<ProductEntity> nameContains(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        String pattern = "%" + name.trim().toLowerCase() + "%";
        return (root, query, cb) -> cb.like(cb.lower(root.get("name")), pattern);
    }

    public static Specification<ProductEntity> priceGreaterOrEqual(Double minPrice) {
        if (minPrice == null) {
            return null;
        }
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("price"), minPrice);
    }

    public static Specification<ProductEntity> priceLessOrEqual(Double maxPrice) {
        if (maxPrice == null) {
            return null;
        }
        return (root, query, cb) -> cb.lessThanOrEqualTo(root.get("price"), maxPrice);
    }

    public static Specification<ProductEntity> stockGreaterOrEqual(Integer minStock) {
        if (minStock == null) {
            return null;
        }
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("stock"), minStock);
    }

    public static Specification<ProductEntity> stockLessOrEqual(Integer maxStock) {
        if (maxStock == null) {
            return null;
        }
        return (root, query, cb) -> cb.lessThanOrEqualTo(root.get("stock"), maxStock);
    }
}
