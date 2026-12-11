package com.pm.providerservice.api.dto.response;

import java.util.List;
import java.util.UUID;

public record ProviderServiceEligibilityResponse(
        UUID providerProfileId,
        UUID serviceItemId,
        boolean providerIdentityVerified,
        boolean catalogueServiceActive,
        boolean qualificationConfigured,
        boolean eligible,
        String qualificationRule,
        List<UUID> requiredSkillIds,
        List<UUID> verifiedRequiredSkillIds,
        List<UUID> missingSkillIds,
        String reason
) {
    public ProviderServiceEligibilityResponse {
        requiredSkillIds = requiredSkillIds == null
                ? List.of()
                : List.copyOf(requiredSkillIds);

        verifiedRequiredSkillIds = verifiedRequiredSkillIds == null
                ? List.of()
                : List.copyOf(verifiedRequiredSkillIds);

        missingSkillIds = missingSkillIds == null
                ? List.of()
                : List.copyOf(missingSkillIds);
    }
}