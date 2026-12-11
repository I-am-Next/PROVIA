package com.pm.servicecatalog.application.dto;

import com.pm.servicecatalog.domain.model.ProviderSkillProposalStatus;

import java.time.Instant;
import java.util.UUID;

public record ProviderSkillProposalResponse(
        UUID id,
        UUID providerId,
        UUID categoryId,
        String proposedSkillName,
        String description,
        ProviderSkillProposalStatus status,
        UUID canonicalSkillId,
        String reviewerUserId,
        String reviewNote,
        Instant createdAt,
        Instant updatedAt
) {
}