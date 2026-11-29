package com.example.enterprise.domain.port;

public record ProductFilter(
        String name,
        Double minPrice,
        Double maxPrice,
        Integer minStock,
        Integer maxStock
) {
    public static ProductFilter empty() {
        return new ProductFilter(null, null, null, null, null);
    }
}
