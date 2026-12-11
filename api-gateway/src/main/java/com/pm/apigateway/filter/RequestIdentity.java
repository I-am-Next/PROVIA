package com.pm.apigateway.filter;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

public record RequestIdentity(
        String userId,
        Set<String> roles,
        boolean authenticated
) {

    public RequestIdentity {

        if (userId == null || userId.isBlank()) {
            throw new IllegalArgumentException(
                    "Request identity userId is required."
            );
        }

        roles = roles == null
                ? Set.of()
                : Collections.unmodifiableSet(
                new LinkedHashSet<>(roles)
        );

        if (authenticated && roles.isEmpty()) {
            throw new IllegalArgumentException(
                    "Authenticated identity must have at least one role."
            );
        }

        if (!authenticated && !roles.isEmpty()) {
            throw new IllegalArgumentException(
                    "Anonymous identity cannot contain roles."
            );
        }
    }
}