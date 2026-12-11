package com.pm.bookingservice.integration.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record ProviderServiceDetailsResponse(
        UUID id,
        UUID providerProfileId,
        UUID providerAuthUserId,
        UUID serviceItemId,
        String serviceName,
        String serviceDescription,
        String categoryName,
        BigDecimal price,
        boolean active,
        boolean acceptingBookings,

        // Provider account and identity verification.
        String providerVerificationStatus,
        boolean providerAccountActive,

        // Catalogue qualification requirements.
        boolean qualificationConfigured,
        String qualificationRule,
        List<UUID> requiredSkillIds,
        List<UUID> verifiedRequiredSkillIds,
        List<UUID> missingSkillIds,

        // Diagnostic information from Provider Service.
        String eligibilityReason
) {

    public ProviderServiceDetailsResponse {
        requiredSkillIds = requiredSkillIds == null
                ? List.of()
                : List.copyOf(requiredSkillIds);

        verifiedRequiredSkillIds = verifiedRequiredSkillIds == null
                ? List.of()
                : List.copyOf(verifiedRequiredSkillIds);

        missingSkillIds = missingSkillIds == null
                ? List.of()
                : List.copyOf(missingSkillIds);

        qualificationRule = qualificationRule == null
                ? "ANY"
                : qualificationRule.trim().toUpperCase();

        providerVerificationStatus =
                providerVerificationStatus == null
                        ? "UNKNOWN"
                        : providerVerificationStatus.trim().toUpperCase();
    }

    /**
     * Backward-compatible constructor for existing tests and callers.
     *
     * New production responses must use the full constructor so that
     * provider verification and qualification data are supplied.
     */
    public ProviderServiceDetailsResponse(
            UUID id,
            UUID providerProfileId,
            UUID providerAuthUserId,
            UUID serviceItemId,
            String serviceName,
            String serviceDescription,
            String categoryName,
            BigDecimal price,
            boolean active,
            boolean acceptingBookings
    ) {
        this(
                id,
                providerProfileId,
                providerAuthUserId,
                serviceItemId,
                serviceName,
                serviceDescription,
                categoryName,
                price,
                active,
                acceptingBookings,
                "UNKNOWN",
                true,
                false,
                "ANY",
                List.of(),
                List.of(),
                List.of(),
                "Eligibility information was not supplied"
        );
    }
}
