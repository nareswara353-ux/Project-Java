package com.example.enterprise.interfaces.rest;

import com.example.enterprise.domain.port.PageResult;
import com.example.enterprise.domain.port.UserRepository;
import com.example.enterprise.domain.user.User;
import com.example.enterprise.interfaces.rest.dto.PageResponse;
import com.example.enterprise.interfaces.rest.dto.UserResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping({"/api/admin/users", "/api/v1/admin/users"})
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

    private final UserRepository userRepository;

    @GetMapping
    public ResponseEntity<PageResponse<UserResponse>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PageResult<User> result = userRepository.findAll(page, size);
        return ResponseEntity.ok(PageResponse.fromResult(result, UserResponse::from));
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserResponse> getById(@PathVariable UUID id) {
        return userRepository.findById(id)
                .map(UserResponse::from)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/disable")
    public ResponseEntity<UserResponse> disable(@PathVariable UUID id) {
        return userRepository.findById(id)
                .map(user -> userRepository.save(user.withEnabled(false)))
                .map(UserResponse::from)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/enable")
    public ResponseEntity<UserResponse> enable(@PathVariable UUID id) {
        return userRepository.findById(id)
                .map(user -> userRepository.save(user.withEnabled(true)))
                .map(UserResponse::from)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}
