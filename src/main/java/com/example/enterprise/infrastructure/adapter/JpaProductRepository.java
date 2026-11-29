package com.example.enterprise.infrastructure.adapter;

import com.example.enterprise.infrastructure.adapter.entity.ProductEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface JpaProductRepository
        extends JpaRepository<ProductEntity, UUID>, JpaSpecificationExecutor<ProductEntity> {

    List<ProductEntity> findByNameContainingIgnoreCase(String namePart);

    Optional<ProductEntity> findByIdAndDeletedFalse(UUID id);

    List<ProductEntity> findByDeletedFalse();

    Page<ProductEntity> findByDeletedFalse(Pageable pageable);

    List<ProductEntity> findByNameContainingIgnoreCaseAndDeletedFalse(String namePart);

    long countByDeletedFalse();
}
