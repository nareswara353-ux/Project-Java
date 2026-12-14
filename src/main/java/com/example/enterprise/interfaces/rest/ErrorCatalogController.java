package com.example.enterprise.interfaces.rest;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping({"/api/errors", "/api/v1/errors"})
public class ErrorCatalogController {

    public record ErrorInfo(String code, int httpStatus, String statusName) {}

    @GetMapping
    public List<ErrorInfo> catalog() {
        return List.of(ErrorCode.values()).stream()
                .map(e -> new ErrorInfo(e.code(), e.status().value(), e.status().name()))
                .toList();
    }
}
