package com.pm.providerservice.application.service;

import com.pm.providerservice.domain.ProviderSkillAssessment;
import com.pm.providerservice.domain.SkillAssessmentType;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface ProviderSkillAssessmentService {

    // Provider operations

    ProviderSkillAssessment requestAssessment(
            Jwt jwt,
            SkillAssessmentType assessmentType,
            List<UUID> providerSkillIds
    );

    List<ProviderSkillAssessment> getMyAssessments(Jwt jwt);

    ProviderSkillAssessment getMyAssessment(
            Jwt jwt,
            UUID assessmentId
    );

    ProviderSkillAssessment createReassessment(
            Jwt jwt,
            UUID previousAssessmentId,
            List<UUID> providerSkillIds
    );

    // Admin operations

    ProviderSkillAssessment scheduleAssessment(
            Jwt adminJwt,
            UUID assessmentId,
            Instant scheduledAt
    );

    ProviderSkillAssessment startAssessment(
            Jwt adminJwt,
            UUID assessmentId
    );

    ProviderSkillAssessment verifyAssessment(
            Jwt adminJwt,
            UUID assessmentId,
            String notes,
            List<UUID> evidenceMediaIds
    );

    ProviderSkillAssessment rejectAssessment(
            Jwt adminJwt,
            UUID assessmentId,
            String notes,
            List<UUID> evidenceMediaIds
    );

    ProviderSkillAssessment requireReassessment(
            Jwt adminJwt,
            UUID assessmentId,
            String notes,
            List<UUID> evidenceMediaIds,
            LocalDate reassessmentDueDate
    );
}