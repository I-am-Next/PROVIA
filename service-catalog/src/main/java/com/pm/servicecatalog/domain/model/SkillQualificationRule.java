package com.pm.servicecatalog.domain.model;

import com.pm.contracts.catalog.ServiceQualificationRuleType;
import jakarta.persistence.*;

import java.util.UUID;

@Entity
@Table(name = "service_skill_qualification_rules")
public class SkillQualificationRule extends BaseEntity {

    @Id
    @Column(name = "service_item_id", nullable = false, updatable = false)
    private UUID serviceItemId;

    @Enumerated(EnumType.STRING)
    @Column(name = "qualification_rule", nullable = false, length = 10)
    private ServiceQualificationRuleType qualificationRule;

    protected SkillQualificationRule() {
    }

    private SkillQualificationRule(
            UUID serviceItemId,
            ServiceQualificationRuleType qualificationRule
    ) {
        this.serviceItemId = requireServiceId(serviceItemId);
        this.qualificationRule = requireRule(qualificationRule);
    }

    public static SkillQualificationRule create(
            UUID serviceItemId,
            ServiceQualificationRuleType qualificationRule
    ) {
        return new SkillQualificationRule(serviceItemId, qualificationRule);
    }

    public void update(ServiceQualificationRuleType qualificationRule) {
        this.qualificationRule = requireRule(qualificationRule);
    }

    private static UUID requireServiceId(UUID value) {
        if (value == null) {
            throw new IllegalArgumentException("Service item ID is required");
        }
        return value;
    }

    private static ServiceQualificationRuleType requireRule(
            ServiceQualificationRuleType value
    ) {
        if (value == null) {
            throw new IllegalArgumentException(
                    "Qualification rule is required"
            );
        }
        return value;
    }

    public UUID getServiceItemId() {
        return serviceItemId;
    }

    public ServiceQualificationRuleType getQualificationRule() {
        return qualificationRule;
    }
}