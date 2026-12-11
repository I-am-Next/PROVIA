
package com.pm.providerservice.api.dto.response;

import com.pm.providerservice.domain.ServiceMode;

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
        ServiceMode serviceMode,
        boolean acceptingBookings,

        String providerVerificationStatus,
        boolean providerAccountActive,

        boolean qualificationConfigured,
        String qualificationRule,
        List<UUID> requiredSkillIds,
        List<UUID> verifiedRequiredSkillIds,
        List<UUID> missingSkillIds,
        String eligibilityReason
) {

    public ProviderServiceDetailsResponse {
        providerVerificationStatus =
                providerVerificationStatus == null
                        ? "UNKNOWN"
                        : providerVerificationStatus;

        qualificationRule =
                qualificationRule == null
                        ? "ANY"
                        : qualificationRule;

        requiredSkillIds = requiredSkillIds == null
                ? List.of() : List.copyOf(requiredSkillIds);

        verifiedRequiredSkillIds = verifiedRequiredSkillIds == null
                ? List.of() : List.copyOf(verifiedRequiredSkillIds);

        missingSkillIds = missingSkillIds == null
                ? List.of() : List.copyOf(missingSkillIds);
    }
}
