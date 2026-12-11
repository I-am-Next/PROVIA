package com.pm.searchservice.domain.model;

import java.math.BigDecimal;
import java.util.UUID;

public record ProviderSearchCriteria(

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

    public ProviderSearchCriteria {

        city = normalize(city);
        state = normalize(state);
        country = normalize(country);
        countryCode = normalize(countryCode);

        page = page == null || page < 0
                ? 0
                : page;

        size = size == null || size <= 0
                ? 20
                : Math.min(size, 100);

        sort = sort == null || sort.isBlank()
                ? "relevance"
                : sort.trim().toLowerCase();

        /*
         * IMPORTANT:
         *
         * Do not default active to true.
         *
         * null means the caller has not requested
         * an active-service filter.
         *
         * true means the caller explicitly wants
         * providers with at least one active service.
         *
         * false is preserved for explicit handling
         * by the search repository.
         */
    }

    /**
     * Backward-compatible constructor for existing callers
     * that do not provide location filters.
     */
    public ProviderSearchCriteria(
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

    private static String normalize(String value) {

        return value == null || value.isBlank()
                ? null
                : value.trim();
    }
}
