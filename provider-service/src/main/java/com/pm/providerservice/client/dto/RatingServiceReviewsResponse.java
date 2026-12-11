package com.pm.providerservice.client.dto;

import com.pm.providerservice.api.dto.RatingResponse;

import java.util.List;
import java.util.UUID;

public record RatingServiceReviewsResponse(
        UUID providerId,
        double averageRating,
        long totalRatings,
        List<RatingResponse> content,
        int page,
        int size,
        int totalPages,
        long totalElements
) {
}
