package com.example.enterprise.application.port;

import com.example.enterprise.domain.Product;

import com.example.enterprise.domain.port.CursorPageResult;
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
    CursorPageResult<Product> getProductsCursor(String cursor, int size);
    List<Product> searchProducts(String namePart);
    List<Product> fulltextSearch(String query, int limit);
    long countProducts();
    void deleteProduct(UUID id);
    Product restoreProduct(UUID id);
    Product adjustStock(UUID id, int delta);

    record CreateCommand(String name, double price, int stock) {}
    record BulkUpdateResult(java.util.UUID id, boolean success, Product product, String error) {}
    record BulkDeleteResult(java.util.UUID id, boolean success, String error) {}

    java.util.List<BulkUpdateResult> bulkUpdate(java.util.List<BulkUpdateItem> items);
    java.util.List<BulkDeleteResult> bulkDelete(java.util.List<UUID> ids);

    record BulkUpdateItem(UUID id, String name, double price, int stock) {}

}
