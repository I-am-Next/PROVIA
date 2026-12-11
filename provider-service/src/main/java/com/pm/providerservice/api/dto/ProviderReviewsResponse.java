package com.pm.providerservice.api.dto;

import java.util.List;
import java.util.UUID;

public record ProviderReviewsResponse(
        UUID providerId,
        double averageRating,
        long totalRatings,
        List<PublicProviderReviewResponse> content,
        int page,
        int size,
        int totalPages,
        long totalElements
) {
}
