package com.pm.providerservice.application.mapper;

import com.pm.providerservice.api.dto.response.ProviderSkillResponse;
import com.pm.providerservice.domain.ProviderSkill;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ProviderSkillMapper {

    public ProviderSkillResponse toResponse(ProviderSkill skill) {
        if (skill == null) {
            return null;
        }

        return new ProviderSkillResponse(
                skill.getId(),
                skill.getCategoryId(),
                skill.getSkillId(),
                skill.getProposedSkillName(),
                skill.getDescription(),
                skill.getStatus(),
                skill.getCreatedAt(),
                skill.getUpdatedAt()
        );
    }

    public List<ProviderSkillResponse> toResponses(
            List<ProviderSkill> skills
    ) {
        return skills.stream()
                .map(this::toResponse)
                .toList();
    }
}