
package com.pm.providerservice.application.mapper;

import com.pm.providerservice.api.dto.response.AdminSkillAssessmentResponse;
import com.pm.providerservice.api.dto.response.OwnerSkillAssessmentResponse;
import com.pm.providerservice.api.dto.response.PublicVerifiedSkillResponse;
import com.pm.providerservice.domain.ProviderSkillAssessment;
import com.pm.providerservice.domain.SkillAssessmentStatus;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ProviderSkillAssessmentMapper {

    public OwnerSkillAssessmentResponse toOwnerResponse(
            ProviderSkillAssessment assessment
    ) {
        return new OwnerSkillAssessmentResponse(
                assessment.getId(),
                assessment.getPreviousAssessment() == null
                        ? null
                        : assessment.getPreviousAssessment().getId(),
                assessment.getAssessedSkills(),
                assessment.getProviderSkills()
                        .stream()
                        .map(skill -> skill.getId())
                        .toList(),
                assessment.getEvidenceMediaIds(),
                assessment.getStatus(),
                assessment.getAssessorUserId(),
                assessment.getScheduledAt(),
                assessment.getStartedAt(),
                assessment.getCompletedAt(),
                assessment.getAssessmentNotes(),
                assessment.getReassessmentDueDate(),
                assessment.getCreatedAt(),
                assessment.getUpdatedAt()
        );
    }

    public AdminSkillAssessmentResponse toAdminResponse(
            ProviderSkillAssessment assessment
    ) {
        return new AdminSkillAssessmentResponse(
                assessment.getId(),
                assessment.getProviderProfile().getId(),
                assessment.getProviderProfile().getAuthUserId(),
                assessment.getProviderProfile().getDisplayName(),
                assessment.getPreviousAssessment() == null
                        ? null
                        : assessment.getPreviousAssessment().getId(),
                assessment.getAssessmentType(),
                assessment.getAssessedSkills(),
                assessment.getEvidenceMediaIds(),
                assessment.getStatus(),
                assessment.getOutcome(),
                assessment.getAssessorUserId(),
                assessment.getScheduledAt(),
                assessment.getStartedAt(),
                assessment.getCompletedAt(),
                assessment.getAssessmentNotes(),
                assessment.getReassessmentDueDate(),
                assessment.getCreatedAt(),
                assessment.getUpdatedAt()
        );
    }

    public PublicVerifiedSkillResponse toPublicResponse(
            ProviderSkillAssessment assessment
    ) {
        if (assessment.getStatus() != SkillAssessmentStatus.VERIFIED) {
            throw new IllegalArgumentException(
                    "Only verified assessments can be publicly displayed"
            );
        }

        return new PublicVerifiedSkillResponse(
                assessment.getId(),
                assessment.getAssessedSkills(),
                assessment.getCompletedAt()
        );
    }

    public List<OwnerSkillAssessmentResponse> toOwnerResponses(
            List<ProviderSkillAssessment> assessments
    ) {
        return assessments.stream()
                .map(this::toOwnerResponse)
                .toList();
    }

    public List<AdminSkillAssessmentResponse> toAdminResponses(
            List<ProviderSkillAssessment> assessments
    ) {
        return assessments.stream()
                .map(this::toAdminResponse)
                .toList();
    }
}
