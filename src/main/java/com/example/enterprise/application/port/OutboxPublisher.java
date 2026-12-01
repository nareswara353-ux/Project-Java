package com.example.enterprise.application.port;

import com.example.enterprise.domain.event.ProductEvent;

public interface OutboxPublisher {
    void save(ProductEvent event);
}
