package com.pm.providerservice.api.dto;

import com.pm.providerservice.client.dto.ProviderRatingSummaryResponse;
import com.pm.providerservice.domain.ProviderProfile;
import com.pm.providerservice.domain.ProviderType;

import java.time.Instant;
import java.util.UUID;

public record OwnerProviderProfileResponse(

        UUID id,

        ProviderType providerType,

        String firstName,

        String lastName,

        String displayName,

        String businessName,

        String email,

        String category,

        String description,

        Integer yearsOfExperience,

        String phone,

        boolean verified,

        double averageRating,

        int ratingCount,

        UUID profilePhotoMediaId,

        UUID businessLogoMediaId,

        Instant createdAt

) {

    public static OwnerProviderProfileResponse from(
            ProviderProfile profile
    ) {
        return new OwnerProviderProfileResponse(
                profile.getId(),
                profile.getProviderType(),
                profile.getFirstName(),
                profile.getLastName(),
                profile.getDisplayName(),
                profile.getBusinessName(),
                profile.getEmail(),
                profile.getCategory(),
                profile.getDescription(),
                profile.getYearsOfExperience(),
                profile.getPhone(),
                profile.isVerified(),
                profile.getAverageRating(),
                profile.getRatingCount(),
                profile.getProfilePhotoMediaId(),
                profile.getBusinessLogoMediaId(),
                profile.getCreatedAt()
        );
    }

    public static OwnerProviderProfileResponse from(
            ProviderProfile profile,
            ProviderRatingSummaryResponse summary
    ) {
        return new OwnerProviderProfileResponse(
                profile.getId(),
                profile.getProviderType(),
                profile.getFirstName(),
                profile.getLastName(),
                profile.getDisplayName(),
                profile.getBusinessName(),
                profile.getEmail(),
                profile.getCategory(),
                profile.getDescription(),
                profile.getYearsOfExperience(),
                profile.getPhone(),
                profile.isVerified(),
                summary.averageRating(),
                (int) summary.totalRatings(),
                profile.getProfilePhotoMediaId(),
                profile.getBusinessLogoMediaId(),
                profile.getCreatedAt()
        );
    }
}
