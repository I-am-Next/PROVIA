package com.pm.providerservice.api.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CreateProviderSkillRequest(

        @NotNull(message = "Skill category is required")
        UUID categoryId,

        UUID skillId,

        @Size(
                max = 150,
                message = "Proposed skill name cannot exceed 150 characters"
        )
        String proposedSkillName,

        @Size(
                max = 1000,
                message = "Skill description cannot exceed 1000 characters"
        )
        String description

) {

    public boolean isCanonicalSkill() {
        return skillId != null;
    }

    public boolean isProposedSkill() {
        return proposedSkillName != null
                && !proposedSkillName.isBlank();
    }

    public void validateSkillChoice() {
        if (isCanonicalSkill() == isProposedSkill()) {
            throw new IllegalArgumentException(
                    "Provide exactly one of skillId or proposedSkillName"
            );
        }
    }
}