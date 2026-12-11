package com.pm.providerservice.application.mapper;

import com.pm.contracts.provider.ProviderOperatingLocationDeletedEvent;
import com.pm.contracts.provider.ProviderOperatingLocationUpdatedEvent;
import com.pm.providerservice.domain.ProviderOperatingLocation;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

@Component
public class ProviderOperatingLocationEventMapper {

    public ProviderOperatingLocationUpdatedEvent toUpdatedEvent(
            ProviderOperatingLocation location
    ) {
        return new ProviderOperatingLocationUpdatedEvent(
                UUID.randomUUID(),
                1,
                Instant.now(),
                location.getProviderProfile().getId(),
                location.getAddressLine1(),
                location.getAddressLine2(),
                location.getCity(),
                location.getState(),
                location.getCountry(),
                location.getCountryCode(),
                location.getPostalCode(),
                location.getLandmark(),
                location.getLatitude(),
                location.getLongitude()
        );
    }

    public ProviderOperatingLocationDeletedEvent toDeletedEvent(
            UUID providerId
    ) {
        return new ProviderOperatingLocationDeletedEvent(
                UUID.randomUUID(),
                1,
                Instant.now(),
                providerId
        );
    }
}