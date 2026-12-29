package com.example.enterprise.domain.port;

import com.example.enterprise.domain.Product;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProductRepository {
    Product save(Product product);
    Optional<Product> findById(UUID id);
    Optional<Product> findByIdIncludingDeleted(UUID id);
    List<Product> findAll();
    PageResult<Product> findAll(int page, int size, String sortBy, String direction);
    PageResult<Product> filter(ProductFilter filter, int page, int size, String sortBy, String direction);
    List<Product> findFirstPage(int limit);
    List<Product> findAfterCursor(String name, UUID id, int limit);
    List<Product> findByNameContaining(String namePart);
    List<Product> fulltextSearch(String query, int limit);
    long count();
    void deleteById(UUID id);
    void restoreById(UUID id);
    boolean existsById(UUID id);
}
