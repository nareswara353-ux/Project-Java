package com.example.enterprise.domain.feature;

import java.time.Instant;

public record FeatureFlag(
        String name,
        boolean enabled,
        int rolloutPercentage,
        String description,
        Instant createdAt,
        Instant updatedAt
) {
    public FeatureFlag {
        if (rolloutPercentage < 0 || rolloutPercentage > 100) {
            throw new IllegalArgumentException("Rollout percentage must be between 0 and 100");
        }
    }

    public boolean isAvailableFor(String identifier) {
        if (!enabled) {
            return false;
        }
        if (rolloutPercentage >= 100) {
            return true;
        }
        if (rolloutPercentage <= 0) {
            return false;
        }
        int bucket = Math.floorMod(identifier.hashCode(), 100);
        return bucket < rolloutPercentage;
    }
}
