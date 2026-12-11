package com.pm.paymentservicenew.security;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

public record AuthenticatedUser(
        UUID userId,
        String email,
        Set<String> roles
) {

    public AuthenticatedUser {
        if (userId == null) {
            throw new IllegalArgumentException("User ID is required.");
        }

        if (roles == null || roles.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one role is required."
            );
        }

        roles = Collections.unmodifiableSet(
                new LinkedHashSet<>(roles)
        );
    }

    /**
     * Compatibility accessor for existing code that expects one role.
     * Authorization must use roles() or granted authorities.
     */
    @Deprecated
    public String role() {
        return roles.iterator().next();
    }

    public boolean hasRole(String role) {
        return roles.contains(role);
    }
}
