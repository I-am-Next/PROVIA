package com.pm.authservice.dto.response;

import java.util.List;
import java.util.UUID;

public record TokenIntrospectionResponse(
        boolean active,
        UUID userId,
        String email,
        List<String> roles,
        Long tokenVersion
) {
    public static TokenIntrospectionResponse inactive() {
        return new TokenIntrospectionResponse(
                false,
                null,
                null,
                List.of(),
                null
        );
    }
}