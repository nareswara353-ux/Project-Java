package com.example.enterprise.interfaces.rest;

import com.example.enterprise.infrastructure.adapter.entity.ProductEntity;
import com.example.enterprise.interfaces.rest.dto.ErrorResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class OptimisticLockingHandlerTest {

    private GlobalExceptionHandler handler;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
    }

    @Test
    void handleOptimisticLock_shouldReturn409() {
        ObjectOptimisticLockingFailureException ex = new ObjectOptimisticLockingFailureException(
                ProductEntity.class, UUID.randomUUID());

        ResponseEntity<ErrorResponse> response = handler.handleOptimisticLock(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(409);
        assertThat(response.getBody().message()).contains("modified by another request");
    }
}
