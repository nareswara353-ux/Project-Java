package com.example.enterprise.domain.port;

import com.example.enterprise.domain.Product;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;

public record Cursor(String name, UUID id) {

    public String encode() {
        String raw = name + "|" + id;
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }

    public static Cursor decode(String encoded) {
        if (encoded == null || encoded.isBlank()) {
            throw new IllegalArgumentException("Cursor cannot be empty");
        }
        try {
            String raw = new String(
                    Base64.getUrlDecoder().decode(encoded), StandardCharsets.UTF_8);
            int sep = raw.lastIndexOf('|');
            if (sep <= 0 || sep == raw.length() - 1) {
                throw new IllegalArgumentException("Invalid cursor format");
            }
            String name = raw.substring(0, sep);
            UUID id = UUID.fromString(raw.substring(sep + 1));
            return new Cursor(name, id);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid cursor: " + encoded);
        }
    }

    public static Cursor of(Product product) {
        return new Cursor(product.name(), product.id());
    }
}
