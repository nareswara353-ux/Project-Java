package com.example.enterprise.interfaces.rest.dto;

import com.example.enterprise.domain.user.Role;
import com.example.enterprise.domain.user.User;

import java.util.Set;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String username,
        Set<Role> roles,
        boolean enabled
) {
    public static UserResponse from(User user) {
        return new UserResponse(
                user.id(),
                user.username(),
                user.roles(),
                user.enabled()
        );
    }
}
