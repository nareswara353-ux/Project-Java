package com.example.enterprise.application.port;

import com.example.enterprise.domain.Product;

import com.example.enterprise.domain.port.PageResult;
import com.example.enterprise.domain.port.ProductFilter;

import java.util.List;
import java.util.UUID;

public interface ProductService {
    Product createProduct(String name, double price, int stock);
    List<Product> createProductsBulk(List<CreateCommand> commands);
    Product updateProduct(UUID id, String name, double price, int stock);
    Product getProductById(UUID id);
    List<Product> getAllProducts();
    PageResult<Product> getAllProducts(int page, int size, String sortBy, String direction);
    PageResult<Product> filterProducts(ProductFilter filter, int page, int size, String sortBy, String direction);
    List<Product> searchProducts(String namePart);
    long countProducts();
    void deleteProduct(UUID id);
    Product restoreProduct(UUID id);
    Product adjustStock(UUID id, int delta);

    record CreateCommand(String name, double price, int stock) {}
}
