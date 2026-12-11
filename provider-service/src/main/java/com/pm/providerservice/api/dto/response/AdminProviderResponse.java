package com.pm.providerservice.api.dto.response;

import com.pm.providerservice.domain.ProviderProfile;
import com.pm.providerservice.domain.ProviderType;

import java.time.Instant;
import java.util.UUID;

public record AdminProviderResponse(

        UUID providerProfileId,

        String authUserId,

        ProviderType providerType,

        String firstName,

        String lastName,

        String displayName,

        String businessName,

        String email,

        String phone,

        String category,

        String description,

        Integer yearsOfExperience,

        boolean identityVerified,

        boolean accountActive,

        boolean acceptingBookings,

        double averageRating,

        int ratingCount,

        UUID profilePhotoMediaId,

        UUID businessLogoMediaId,

        Instant createdAt,

        ProviderVerificationResponse latestVerification

) {

    public static AdminProviderResponse from(
            ProviderProfile profile,
            ProviderVerificationResponse latestVerification
    ) {
        return new AdminProviderResponse(
                profile.getId(),
                profile.getAuthUserId(),
                profile.getProviderType(),
                profile.getFirstName(),
                profile.getLastName(),
                profile.getDisplayName(),
                profile.getBusinessName(),
                profile.getEmail(),
                profile.getPhone(),
                profile.getCategory(),
                profile.getDescription(),
                profile.getYearsOfExperience(),
                profile.isVerified(),
                profile.isAccountActive(),
                profile.isAcceptingBookings(),
                profile.getAverageRating(),
                profile.getRatingCount(),
                profile.getProfilePhotoMediaId(),
                profile.getBusinessLogoMediaId(),
                profile.getCreatedAt(),
                latestVerification
        );
    }
}