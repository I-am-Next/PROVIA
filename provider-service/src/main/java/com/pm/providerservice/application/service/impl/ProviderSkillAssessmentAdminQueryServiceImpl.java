package com.pm.providerservice.application.service.impl;

import com.pm.providerservice.application.service.ProviderSkillAssessmentAdminQueryService;
import com.pm.providerservice.domain.ProviderSkillAssessment;
import com.pm.providerservice.domain.SkillAssessmentStatus;
import com.pm.providerservice.repository.ProviderSkillAssessmentRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class ProviderSkillAssessmentAdminQueryServiceImpl
        implements ProviderSkillAssessmentAdminQueryService {

    private final ProviderSkillAssessmentRepository assessmentRepository;

    public ProviderSkillAssessmentAdminQueryServiceImpl(
            ProviderSkillAssessmentRepository assessmentRepository
    ) {
        this.assessmentRepository = assessmentRepository;
    }

    @Override
    public List<ProviderSkillAssessment> getAssessments(
            SkillAssessmentStatus status
    ) {
        if (status != null) {
            return assessmentRepository
                    .findAllByStatusOrderByCreatedAtAsc(status);
        }

        return assessmentRepository.findAll(
                Sort.by(Sort.Direction.DESC, "createdAt")
        );
    }

    @Override
    public ProviderSkillAssessment getAssessment(UUID assessmentId) {
        return assessmentRepository.findById(assessmentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Skill assessment not found"
                ));
    }
}
