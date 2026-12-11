package com.pm.providerservice.api.dto;

import java.time.Instant;
import java.util.UUID;

public record PublicProviderReviewResponse(
        UUID id,
        String reviewerRole,
        int score,
        String comment,
        Instant createdAt,
        Instant updatedAt
) {
}
