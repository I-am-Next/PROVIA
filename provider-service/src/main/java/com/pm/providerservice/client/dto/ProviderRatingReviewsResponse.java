package com.pm.providerservice.client.dto;

import java.util.List;
import java.util.UUID;

public record ProviderRatingReviewsResponse(
        UUID providerId,
        double averageRating,
        long totalRatings,
        List<RatingReviewResponse> content,
        int page,
        int size,
        int totalPages,
        long totalElements
) {
}
