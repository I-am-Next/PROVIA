package com.pm.providerservice.api.dto;

import java.time.Instant;
import java.util.UUID;

public record RatingResponse(
        UUID id,
        UUID bookingId,
        UUID reviewerUserId,
        String reviewerRole,
        UUID revieweeUserId,
        String revieweeRole,
        int score,
        String comment,
        Instant createdAt,
        Instant updatedAt
) {
}
