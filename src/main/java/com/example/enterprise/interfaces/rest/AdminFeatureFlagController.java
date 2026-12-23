package com.example.enterprise.interfaces.rest;

import com.example.enterprise.domain.port.FeatureFlagService;
import com.example.enterprise.interfaces.rest.dto.FeatureFlagResponse;
import com.example.enterprise.interfaces.rest.dto.FeatureFlagUpdateRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping({"/api/admin/feature-flags", "/api/v1/admin/feature-flags"})
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminFeatureFlagController {

    private final FeatureFlagService featureFlagService;

    @GetMapping
    public ResponseEntity<List<FeatureFlagResponse>> list() {
        List<FeatureFlagResponse> responses = featureFlagService.listAll().stream()
                .map(FeatureFlagResponse::from)
                .toList();
        return ResponseEntity.ok(responses);
    }

    @PutMapping
    public ResponseEntity<FeatureFlagResponse> upsert(@Valid @RequestBody FeatureFlagUpdateRequest request) {
        var saved = featureFlagService.upsert(
                request.name(), request.enabled(), request.rolloutPercentage(), request.description());
        return ResponseEntity.ok(FeatureFlagResponse.from(saved));
    }

    @DeleteMapping("/{name}")
    public ResponseEntity<Void> delete(@PathVariable String name) {
        featureFlagService.delete(name);
        return ResponseEntity.noContent().build();
    }
}
