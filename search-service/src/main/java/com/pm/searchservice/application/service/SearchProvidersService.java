package com.pm.searchservice.application.service;

import com.pm.searchservice.domain.model.ProviderSearchCriteria;
import com.pm.searchservice.domain.model.ProviderSearchDocument;
import com.pm.searchservice.domain.model.SearchResult;
import com.pm.searchservice.domain.ports.in.SearchProvidersUseCase;
import com.pm.searchservice.domain.ports.out.ProviderSearchRepository;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

@Service
public class SearchProvidersService
        implements SearchProvidersUseCase {

    private final ProviderSearchRepository providerSearchRepository;

    public SearchProvidersService(
            ProviderSearchRepository providerSearchRepository
    ) {
        this.providerSearchRepository = providerSearchRepository;
    }

    @Override
    public SearchResult<ProviderSearchDocument> searchProviders(
            ProviderSearchCriteria criteria
    ) {

        /*
         * If no city/area was supplied, perform the
         * normal search using the supplied criteria.
         */
        if (!hasText(criteria.city())) {
            return providerSearchRepository.search(criteria);
        }

        /*
         * PRIORITY 1:
         * Search by city/area only.
         *
         * State is deliberately excluded from this query.
         */
        ProviderSearchCriteria cityCriteria =
                copyWithLocation(
                        criteria,
                        criteria.city(),
                        null
                );

        SearchResult<ProviderSearchDocument> cityResults =
                providerSearchRepository.search(cityCriteria);

        /*
         * Return city results immediately when matches exist.
         */
        if (cityResults.totalElements() > 0) {
            return cityResults;
        }

        /*
         * No city/area match.
         * If state is unavailable, return the empty result.
         */
        if (!hasText(criteria.state())) {
            return cityResults;
        }

        /*
         * PRIORITY 2:
         * Fall back to state-only search.
         *
         * City is deliberately excluded from this query.
         */
        ProviderSearchCriteria stateCriteria =
                copyWithLocation(
                        criteria,
                        null,
                        criteria.state()
                );

        return providerSearchRepository.search(stateCriteria);
    }

    @Override
    public Optional<ProviderSearchDocument> getProvider(
            UUID providerId
    ) {
        return providerSearchRepository.findByProviderId(providerId);
    }

    private ProviderSearchCriteria copyWithLocation(
            ProviderSearchCriteria original,
            String city,
            String state
    ) {
        return new ProviderSearchCriteria(
                original.query(),
                original.categoryId(),
                original.serviceItemId(),
                original.minPrice(),
                original.maxPrice(),
                original.minRating(),
                original.verified(),
                original.active(),
                city,
                state,
                original.country(),
                original.countryCode(),
                original.page(),
                original.size(),
                original.sort()
        );
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
