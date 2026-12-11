package com.pm.authservice.dto.response;

import java.util.List;
import java.util.UUID;

public record AdminRoleProvisioningResponse(
        UUID userId,
        String email,
        List<String> roles,
        boolean enabled,
        long tokenVersion
) {
}
