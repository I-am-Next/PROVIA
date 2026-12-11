package com.pm.bookingservice.integration.dto;

import java.time.Instant;
import java.util.UUID;

public record CustomerSummaryResponse(
        UUID userId,
        String displayName,
        String city,
        String state,
        String country,
        Instant memberSince
) {
}