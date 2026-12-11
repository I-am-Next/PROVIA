package com.pm.providerservice.application.mapper;

import com.pm.contracts.provider.ProviderCreatedEvent;
import com.pm.contracts.provider.ProviderUpdatedEventV2;
import com.pm.providerservice.domain.ProviderProfile;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

@Component
public class ProviderEventMapper {

    public ProviderCreatedEvent toCreatedEvent(
            ProviderProfile profile
    ) {
        return new ProviderCreatedEvent(
                UUID.randomUUID(),
                1,
                Instant.now(),
                profile.getId(),
                profile.getAuthUserId(),
                resolveLegacyProviderName(profile),
                profile.getEmail(),
                profile.getCategory(),
                profile.getDescription(),
                profile.getPhone(),
                profile.isVerified(),
                profile.getProfilePhotoMediaId()
        );
    }

    public ProviderUpdatedEventV2 toUpdatedEvent(
            ProviderProfile profile
    ) {
        return new ProviderUpdatedEventV2(
                UUID.randomUUID(),
                2,
                Instant.now(),
                profile.getId(),
                profile.getAuthUserId(),
                resolveLegacyProviderName(profile),
                profile.getEmail(),
                profile.getCategory(),
                profile.getDescription(),
                profile.getPhone(),
                profile.isVerified(),
                profile.getProfilePhotoMediaId(),
                profile.getYearsOfExperience()
        );
    }

    private String resolveLegacyProviderName(
            ProviderProfile profile
    ) {
        if (profile.getBusinessName() != null
                && !profile.getBusinessName().isBlank()) {
            return profile.getBusinessName();
        }

        return profile.getDisplayName();
    }
}
