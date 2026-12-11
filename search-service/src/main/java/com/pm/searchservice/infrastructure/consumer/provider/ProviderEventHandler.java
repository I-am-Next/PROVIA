package com.pm.searchservice.infrastructure.consumer.provider;

import com.pm.contracts.provider.*;
import com.pm.searchservice.domain.model.ProviderSearchDocument;
import com.pm.searchservice.domain.ports.out.ProviderSearchRepository;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ProviderEventHandler {

    private final ProviderSearchRepository providerRepository;

    public ProviderEventHandler(
            ProviderSearchRepository providerRepository
    ) {
        this.providerRepository = providerRepository;
    }

    public void handle(ProviderCreatedEvent event) {
        providerRepository.save(
                new ProviderSearchDocument(
                        event.providerId(),
                        event.businessName(),
                        event.description(),
                        null, // yearsOfExperience
                        null, // location
                        null, // rating
                        0,    // reviewCount
                        event.verified(),
                        event.profilePhotoMediaId(),
                        List.of()
                )
        );
    }

    public void handle(ProviderUpdatedEvent event) {
        ProviderSearchDocument existing = findExisting(event.providerId());

        providerRepository.save(new ProviderSearchDocument(
                event.providerId(),
                event.businessName(),
                event.description(),
                existing == null ? null : existing.getYearsOfExperience(),
                existing == null ? null : existing.getLocation(),
                existing == null ? null : existing.getAddressLine1(),
                existing == null ? null : existing.getAddressLine2(),
                existing == null ? null : existing.getCity(),
                existing == null ? null : existing.getState(),
                existing == null ? null : existing.getCountry(),
                existing == null ? null : existing.getCountryCode(),
                existing == null ? null : existing.getPostalCode(),
                existing == null ? null : existing.getLandmark(),
                existing == null ? null : existing.getLatitude(),
                existing == null ? null : existing.getLongitude(),
                existing == null ? null : existing.getRating(),
                existing == null ? 0 : existing.getReviewCount(),
                event.verified(),
                event.profilePhotoMediaId(),
                existing == null ? List.of() : existing.getServices(),
                existing == null || existing.isAccountActive(),
                existing == null ? 0 : existing.getAccountStatusVersion()
        ));
    }

    public void handle(ProviderUpdatedEventV2 event) {
        ProviderSearchDocument existing = findExisting(event.providerId());

        providerRepository.save(new ProviderSearchDocument(
                event.providerId(),
                event.businessName(),
                event.description(),
                event.yearsOfExperience(),
                existing == null ? null : existing.getLocation(),
                existing == null ? null : existing.getAddressLine1(),
                existing == null ? null : existing.getAddressLine2(),
                existing == null ? null : existing.getCity(),
                existing == null ? null : existing.getState(),
                existing == null ? null : existing.getCountry(),
                existing == null ? null : existing.getCountryCode(),
                existing == null ? null : existing.getPostalCode(),
                existing == null ? null : existing.getLandmark(),
                existing == null ? null : existing.getLatitude(),
                existing == null ? null : existing.getLongitude(),
                existing == null ? null : existing.getRating(),
                existing == null ? 0 : existing.getReviewCount(),
                event.verified(),
                event.profilePhotoMediaId(),
                existing == null ? List.of() : existing.getServices(),
                existing == null || existing.isAccountActive(),
                existing == null ? 0 : existing.getAccountStatusVersion()
        ));
    }

    public void handle(ProviderOperatingLocationUpdatedEvent event) {
        ProviderSearchDocument existing = findExisting(event.providerId());

        providerRepository.save(new ProviderSearchDocument(
                event.providerId(),
                existing == null ? null : existing.getProviderName(),
                existing == null ? null : existing.getDescription(),
                existing == null ? null : existing.getYearsOfExperience(),
                buildLocationLabel(event),
                event.addressLine1(),
                event.addressLine2(),
                event.city(),
                event.state(),
                event.country(),
                event.countryCode(),
                event.postalCode(),
                event.landmark(),
                event.latitude(),
                event.longitude(),
                existing == null ? null : existing.getRating(),
                existing == null ? 0 : existing.getReviewCount(),
                existing != null && existing.isVerified(),
                existing == null ? null : existing.getProfilePhotoMediaId(),
                existing == null ? List.of() : existing.getServices(),
                existing == null || existing.isAccountActive(),
                existing == null ? 0 : existing.getAccountStatusVersion()
        ));
    }

    public void handle(ProviderOperatingLocationDeletedEvent event) {
        ProviderSearchDocument existing = findExisting(event.providerId());

        if (existing == null) {
            return;
        }

        providerRepository.save(new ProviderSearchDocument(
                existing.getProviderId(),
                existing.getProviderName(),
                existing.getDescription(),
                existing.getYearsOfExperience(),
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                existing.getRating(),
                existing.getReviewCount(),
                existing.isVerified(),
                existing.getProfilePhotoMediaId(),
                existing.getServices(),
                existing.isAccountActive(),
                existing.getAccountStatusVersion()
        ));
    }

    public void handle(ProviderAccountStatusUpdatedEvent event) {
        ProviderSearchDocument existing = findExisting(event.providerId());

        if (existing != null
                && event.stateVersion() <= existing.getAccountStatusVersion()) {
            return;
        }

        providerRepository.save(new ProviderSearchDocument(
                event.providerId(),
                existing == null ? null : existing.getProviderName(),
                existing == null ? null : existing.getDescription(),
                existing == null ? null : existing.getYearsOfExperience(),
                existing == null ? null : existing.getLocation(),
                existing == null ? null : existing.getAddressLine1(),
                existing == null ? null : existing.getAddressLine2(),
                existing == null ? null : existing.getCity(),
                existing == null ? null : existing.getState(),
                existing == null ? null : existing.getCountry(),
                existing == null ? null : existing.getCountryCode(),
                existing == null ? null : existing.getPostalCode(),
                existing == null ? null : existing.getLandmark(),
                existing == null ? null : existing.getLatitude(),
                existing == null ? null : existing.getLongitude(),
                existing == null ? null : existing.getRating(),
                existing == null ? 0 : existing.getReviewCount(),
                existing != null && existing.isVerified(),
                existing == null ? null : existing.getProfilePhotoMediaId(),
                existing == null ? List.of() : existing.getServices(),
                event.accountActive(),
                event.stateVersion()
        ));
    }

    public void handle(ProviderDeletedEvent event) {
        providerRepository.deleteByProviderId(event.providerId());
    }

    private ProviderSearchDocument findExisting(java.util.UUID providerId) {
        return providerRepository.findByProviderId(providerId).orElse(null);
    }

    private String buildLocationLabel(
            ProviderOperatingLocationUpdatedEvent event
    ) {
        return java.util.stream.Stream.of(
                        event.city(),
                        event.state(),
                        event.country()
                )
                .filter(value -> value != null && !value.isBlank())
                .collect(java.util.stream.Collectors.joining(", "));
    }
}