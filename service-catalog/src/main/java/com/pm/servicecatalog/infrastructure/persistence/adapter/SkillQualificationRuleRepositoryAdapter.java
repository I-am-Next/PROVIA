package com.pm.servicecatalog.infrastructure.persistence.adapter;

import com.pm.servicecatalog.domain.model.SkillQualificationRule;
import com.pm.servicecatalog.domain.ports.out.SkillQualificationRuleRepository;
import com.pm.servicecatalog.infrastructure.persistence.jpa.JpaSkillQualificationRuleRepository;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
public class SkillQualificationRuleRepositoryAdapter
        implements SkillQualificationRuleRepository {

    private final JpaSkillQualificationRuleRepository repository;

    public SkillQualificationRuleRepositoryAdapter(
            JpaSkillQualificationRuleRepository repository
    ) {
        this.repository = repository;
    }

    @Override
    public SkillQualificationRule save(SkillQualificationRule rule) {
        return repository.save(rule);
    }

    @Override
    public Optional<SkillQualificationRule> findByServiceItemId(
            UUID serviceItemId
    ) {
        return repository.findById(serviceItemId);
    }
}