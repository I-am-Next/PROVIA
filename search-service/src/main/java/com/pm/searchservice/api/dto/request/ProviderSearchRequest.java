package com.pm.searchservice.api.dto.request;

import java.math.BigDecimal;
import java.util.UUID;

public record ProviderSearchRequest(
        String query,
        UUID categoryId,
        UUID serviceItemId,
        BigDecimal minPrice,
        BigDecimal maxPrice,
        BigDecimal minRating,
        Boolean verified,
        Boolean active,

        String city,
        String state,
        String country,
        String countryCode,

        Integer page,
        Integer size,
        String sort
) {
    // Backward-compatible constructor for existing callers.
    public ProviderSearchRequest(
            String query,
            UUID categoryId,
            UUID serviceItemId,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            BigDecimal minRating,
            Boolean verified,
            Boolean active,
            Integer page,
            Integer size,
            String sort
    ) {
        this(
                query,
                categoryId,
                serviceItemId,
                minPrice,
                maxPrice,
                minRating,
                verified,
                active,
                null,
                null,
                null,
                null,
                page,
                size,
                sort
        );
    }
}