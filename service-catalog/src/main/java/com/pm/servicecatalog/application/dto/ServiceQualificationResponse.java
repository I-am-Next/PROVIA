package com.pm.servicecatalog.application.dto;

import com.pm.contracts.catalog.ServiceQualificationRuleType;

import java.util.List;
import java.util.UUID;

public record ServiceQualificationResponse(
        UUID serviceItemId,
        ServiceQualificationRuleType qualificationRule,
        List<CatalogSkillResponse> requiredSkills
) {
}