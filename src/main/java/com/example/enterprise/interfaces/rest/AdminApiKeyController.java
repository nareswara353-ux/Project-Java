package com.example.enterprise.interfaces.rest;

import com.example.enterprise.application.port.ApiKeyService;
import com.example.enterprise.domain.apikey.ApiKey;
import com.example.enterprise.interfaces.rest.dto.ApiKeyCreateRequest;
import com.example.enterprise.interfaces.rest.dto.ApiKeyCreateResponse;
import com.example.enterprise.interfaces.rest.dto.ApiKeyResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping({"/api/admin/api-keys", "/api/v1/admin/api-keys"})
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminApiKeyController {

    private final ApiKeyService apiKeyService;

    @PostMapping
    public ResponseEntity<ApiKeyCreateResponse> create(@Valid @RequestBody ApiKeyCreateRequest request) {
        Duration ttl = request.ttlHours() != null ? Duration.ofHours(request.ttlHours()) : null;
        ApiKeyService.CreateResult result = apiKeyService.create(
                request.name(), request.scopes(), ttl);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ApiKeyCreateResponse(result.plainKey(), ApiKeyResponse.from(result.apiKey())));
    }

    @GetMapping
    public ResponseEntity<List<ApiKeyResponse>> list() {
        List<ApiKeyResponse> responses = apiKeyService.list().stream()
                .map(ApiKeyResponse::from)
                .toList();
        return ResponseEntity.ok(responses);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> revoke(@PathVariable UUID id) {
        apiKeyService.revoke(id);
        return ResponseEntity.noContent().build();
    }
}
