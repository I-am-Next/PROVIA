package com.pm.providerservice.api.dto;

import com.pm.providerservice.domain.ProviderProfile;
import com.pm.providerservice.domain.ProviderType;

import java.util.List;
import java.util.UUID;

public record PublicProviderProfileResponse(

        UUID id,

        ProviderType providerType,

        String firstName,

        String lastName,

        String displayName,

        String businessName,

        String category,

        String description,

        Integer yearsOfExperience,

        boolean verified,

        boolean skillsVerified,

        List<String> verifiedSkills,

        double averageRating,

        int ratingCount,

        UUID profilePhotoMediaId,

        UUID businessLogoMediaId

) {

    public static PublicProviderProfileResponse from(
            ProviderProfile profile,
            List<String> verifiedSkills
    ) {
        return from(
                profile,
                verifiedSkills,
                profile.getAverageRating(),
                profile.getRatingCount()
        );
    }

    public static PublicProviderProfileResponse from(
            ProviderProfile profile,
            List<String> verifiedSkills,
            double averageRating,
            int ratingCount
    ) {
        List<String> skills = verifiedSkills == null
                ? List.of()
                : List.copyOf(verifiedSkills);

        return new PublicProviderProfileResponse(
                profile.getId(),
                profile.getProviderType(),
                profile.getFirstName(),
                profile.getLastName(),
                profile.getDisplayName(),
                profile.getBusinessName(),
                profile.getCategory(),
                profile.getDescription(),
                profile.getYearsOfExperience(),
                profile.isVerified(),
                !skills.isEmpty(),
                skills,
                averageRating,
                ratingCount,
                profile.getProfilePhotoMediaId(),
                profile.getBusinessLogoMediaId()
        );
    }
}