package com.example.enterprise.domain.port;

import com.example.enterprise.domain.feature.FeatureFlag;

import java.util.List;
import java.util.Optional;

public interface FeatureFlagService {
    boolean isEnabled(String flagName);
    boolean isEnabled(String flagName, String identifier);
    Optional<FeatureFlag> find(String flagName);
    List<FeatureFlag> listAll();
    FeatureFlag upsert(String name, boolean enabled, int rolloutPercentage, String description);
    void delete(String name);
}
