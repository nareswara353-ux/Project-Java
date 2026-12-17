package com.example.enterprise.interfaces.graphql;

import com.example.enterprise.domain.Product;

public record ProductGql(
        String id,
        String name,
        double price,
        int stock,
        boolean available
) {
    public static ProductGql from(Product product) {
        return new ProductGql(
                product.id().toString(),
                product.name(),
                product.price(),
                product.stock(),
                product.isAvailable()
        );
    }
}
