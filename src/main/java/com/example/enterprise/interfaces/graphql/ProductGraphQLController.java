package com.example.enterprise.interfaces.graphql;

import com.example.enterprise.application.port.ProductService;
import com.example.enterprise.domain.Product;
import com.example.enterprise.domain.port.PageResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;

import java.util.List;
import java.util.UUID;

@Controller
@RequiredArgsConstructor
@Slf4j
public class ProductGraphQLController {

    private final ProductService productService;

    @QueryMapping
    public ProductPageGql products(@Argument int page, @Argument int size) {
        PageResult<Product> result = productService.getAllProducts(page, size, "name", "ASC");
        return ProductPageGql.from(result);
    }

    @QueryMapping
    public ProductGql product(@Argument String id) {
        return ProductGql.from(productService.getProductById(UUID.fromString(id)));
    }

    @QueryMapping
    public List<ProductGql> searchProducts(@Argument String name) {
        return productService.searchProducts(name).stream()
                .map(ProductGql::from)
                .toList();
    }

    @QueryMapping
    public int countProducts() {
        return (int) Math.min(Integer.MAX_VALUE, productService.countProducts());
    }

    @MutationMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ProductGql createProduct(@Argument ProductInputGql input) {
        Product created = productService.createProduct(input.name(), input.price(), input.stock());
        log.info("GraphQL createProduct: id={}, name={}", created.id(), created.name());
        return ProductGql.from(created);
    }

    @MutationMapping
    @PreAuthorize("hasRole('ADMIN')")
    public boolean deleteProduct(@Argument String id) {
        productService.deleteProduct(UUID.fromString(id));
        log.info("GraphQL deleteProduct: id={}", id);
        return true;
    }

    @MutationMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ProductGql adjustStock(@Argument String id, @Argument int delta) {
        Product adjusted = productService.adjustStock(UUID.fromString(id), delta);
        log.info("GraphQL adjustStock: id={}, newStock={}", id, adjusted.stock());
        return ProductGql.from(adjusted);
    }
}
