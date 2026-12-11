package com.pm.searchservice.infrastructure.consumer.rating;

import com.pm.contracts.rating.CustomerRatedEvent;
import com.pm.contracts.rating.CustomerRatingDeletedEvent;
import com.pm.contracts.rating.CustomerRatingUpdatedEvent;
import com.pm.searchservice.domain.model.ProviderSearchDocument;
import com.pm.searchservice.domain.ports.out.ProviderSearchRepository;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

@Component
public class RatingEventHandler {

    private final ProviderSearchRepository providerRepository;

    public RatingEventHandler(
            ProviderSearchRepository providerRepository
    ) {
        this.providerRepository = providerRepository;
    }

    public void handle(CustomerRatedEvent event) {
        updateRating(
                event.providerId(),
                event.averageRating(),
                event.totalRatings()
        );
    }

    public void handle(CustomerRatingUpdatedEvent event) {
        updateRating(
                event.providerId(),
                event.averageRating(),
                event.totalRatings()
        );
    }

    public void handle(CustomerRatingDeletedEvent event) {
        updateRating(
                event.providerId(),
                event.averageRating(),
                event.totalRatings()
        );
    }

    private void updateRating(
            UUID providerId,
            Double averageRating,
            Long totalRatings
    ) {
        if (providerId == null) {
            throw new IllegalArgumentException(
                    "Provider ID cannot be null when processing rating event"
            );
        }

        ProviderSearchDocument existing =
                providerRepository.findByProviderId(providerId)
                        .orElseThrow(() -> new IllegalStateException(
                                "Provider search document not found: " + providerId
                        ));

        BigDecimal rating = averageRating == null
                ? null
                : BigDecimal.valueOf(averageRating);

        int reviewCount = totalRatings == null
                ? 0
                : Math.toIntExact(totalRatings);

        providerRepository.save(new ProviderSearchDocument(
                existing.getProviderId(),
                existing.getProviderName(),
                existing.getDescription(),
                existing.getYearsOfExperience(),
                existing.getLocation(),
                existing.getAddressLine1(),
                existing.getAddressLine2(),
                existing.getCity(),
                existing.getState(),
                existing.getCountry(),
                existing.getCountryCode(),
                existing.getPostalCode(),
                existing.getLandmark(),
                existing.getLatitude(),
                existing.getLongitude(),
                rating,
                reviewCount,
                existing.isVerified(),
                existing.getProfilePhotoMediaId(),
                existing.getServices(),
                existing.isAccountActive(),
                existing.getAccountStatusVersion()
        ));
    }
}