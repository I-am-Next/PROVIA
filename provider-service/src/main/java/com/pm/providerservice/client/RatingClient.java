
package com.pm.providerservice.client;

import com.pm.providerservice.client.dto.ProviderRatingSummaryResponse;
import com.pm.providerservice.client.dto.RatingServiceReviewsResponse;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.UUID;

@FeignClient(
        name = "rating-service",
        url = "${services.rating.url}"
)
public interface RatingClient {

    @GetMapping("/api/v1/ratings/providers/{providerId}/summary")
    ProviderRatingSummaryResponse getProviderRatingSummary(
            @PathVariable("providerId") UUID providerId
    );

    @GetMapping("/api/v1/ratings/providers/{providerId}/reviews")
    RatingServiceReviewsResponse getProviderReviews(
            @PathVariable("providerId") UUID providerId,
            @RequestParam("page") int page,
            @RequestParam("size") int size
    );
}
