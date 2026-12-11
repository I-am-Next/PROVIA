package com.pm.authservice.dto.response;

import com.pm.authservice.model.Role;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

public record AdminUserIdentityResponse(
        UUID userId,
        String fullName,
        String email,
        Set<Role> roles,
        boolean enabled,
        boolean emailVerified,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public AdminUserIdentityResponse {
        roles = roles == null ? Set.of() : Set.copyOf(roles);
    }
}