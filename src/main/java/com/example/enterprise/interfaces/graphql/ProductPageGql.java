package com.example.enterprise.interfaces.graphql;

import com.example.enterprise.domain.Product;
import com.example.enterprise.domain.port.PageResult;

import java.util.List;

public record ProductPageGql(
        List<ProductGql> content,
        int page,
        int size,
        int totalElements,
        int totalPages,
        boolean first,
        boolean last
) {
    public static ProductPageGql from(PageResult<Product> result) {
        return new ProductPageGql(
                result.content().stream().map(ProductGql::from).toList(),
                result.page(),
                result.size(),
                (int) Math.min(Integer.MAX_VALUE, result.totalElements()),
                result.totalPages(),
                result.first(),
                result.last()
        );
    }
}
