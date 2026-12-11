package com.pm.providerservice.client.dto;

import java.time.Instant;
import java.util.UUID;

public record RatingReviewResponse(
        UUID id,
        String reviewerRole,
        int score,
        String comment,
        Instant createdAt,
        Instant updatedAt
) {
}
