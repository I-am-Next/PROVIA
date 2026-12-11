package com.pm.providerservice.api.dto.response;

import com.pm.providerservice.domain.ProviderSkillStatus;

import java.time.Instant;
import java.util.UUID;

public record ProviderSkillResponse(
        UUID id,
        UUID categoryId,
        UUID skillId,
        String proposedSkillName,
        String description,
        ProviderSkillStatus status,
        Instant createdAt,
        Instant updatedAt
) {
}