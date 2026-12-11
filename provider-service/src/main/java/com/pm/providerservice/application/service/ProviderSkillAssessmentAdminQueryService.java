package com.pm.providerservice.application.service;

import com.pm.providerservice.domain.ProviderSkillAssessment;
import com.pm.providerservice.domain.SkillAssessmentStatus;

import java.util.List;
import java.util.UUID;

public interface ProviderSkillAssessmentAdminQueryService {

    List<ProviderSkillAssessment> getAssessments(
            SkillAssessmentStatus status
    );

    ProviderSkillAssessment getAssessment(UUID assessmentId);
}
