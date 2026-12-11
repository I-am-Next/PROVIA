package com.pm.servicecatalog.domain.ports.out;

import com.pm.servicecatalog.domain.model.SkillQualificationRule;

import java.util.Optional;
import java.util.UUID;

public interface SkillQualificationRuleRepository {

    SkillQualificationRule save(SkillQualificationRule rule);

    Optional<SkillQualificationRule> findByServiceItemId(UUID serviceItemId);
}