package com.example.enterprise.interfaces.rest.dto;

import com.example.enterprise.domain.feature.FeatureFlag;

import java.time.Instant;

public record FeatureFlagResponse(
        String name,
        boolean enabled,
        int rolloutPercentage,
        String description,
        Instant createdAt,
        Instant updatedAt
) {
    public static FeatureFlagResponse from(FeatureFlag flag) {
        return new FeatureFlagResponse(
                flag.name(),
                flag.enabled(),
                flag.rolloutPercentage(),
                flag.description(),
                flag.createdAt(),
                flag.updatedAt()
        );
    }
}
