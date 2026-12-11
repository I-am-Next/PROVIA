package com.pm.servicecatalog.application.dto;

import com.pm.contracts.catalog.ServiceQualificationRuleType;

import java.util.List;
import java.util.UUID;

public record ServiceItemResponse(
        UUID id,
        String name,
        String description,
        UUID categoryId,
        String categoryName,
        boolean active,
        ServiceQualificationRuleType qualificationRule,
        List<CatalogSkillResponse> requiredSkills
) {
    public ServiceItemResponse {
        qualificationRule = qualificationRule == null
                ? ServiceQualificationRuleType.ANY
                : qualificationRule;

        requiredSkills = requiredSkills == null
                ? List.of()
                : List.copyOf(requiredSkills);
    }

    /*
     * Backward-compatible constructor for existing callers.
     */
    public ServiceItemResponse(
            UUID id,
            String name,
            String description,
            UUID categoryId,
            String categoryName,
            boolean active
    ) {
        this(
                id,
                name,
                description,
                categoryId,
                categoryName,
                active,
                ServiceQualificationRuleType.ANY,
                List.of()
        );
    }
}