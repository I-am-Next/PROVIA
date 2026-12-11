package com.pm.servicecatalog.infrastructure.persistence.jpa;

import com.pm.servicecatalog.domain.model.SkillQualificationRule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface JpaSkillQualificationRuleRepository
        extends JpaRepository<SkillQualificationRule, UUID> {
}