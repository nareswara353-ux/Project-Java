package com.example.enterprise.interfaces.graphql;

public record ProductInputGql(
        String name,
        double price,
        int stock
) {}
