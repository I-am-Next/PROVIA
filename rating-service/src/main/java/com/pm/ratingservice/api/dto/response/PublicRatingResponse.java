package com.pm.ratingservice.api.dto.response;

import com.pm.ratingservice.domain.entity.Rating;
import com.pm.ratingservice.domain.enums.ReviewerRole;

import java.time.Instant;
import java.util.UUID;

public record PublicRatingResponse(
        UUID id,
        ReviewerRole reviewerRole,
        int score,
        String comment,
        Instant createdAt,
        Instant updatedAt
) {

    public static PublicRatingResponse from(Rating rating) {

        return new PublicRatingResponse(
                rating.getId(),
                rating.getReviewerRole(),
                rating.getScore(),
                rating.getComment(),
                rating.getCreatedAt(),
                rating.getUpdatedAt()
        );
    }
}
