package com.pm.servicecatalog.infrastructure.outbox;

import com.pm.contracts.catalog.*;
import com.pm.contracts.common.DomainEvent;
import com.pm.contracts.provider.ProviderSkillProposalReviewedEvent;
import org.springframework.stereotype.Component;

@Component
public class OutboxEventTypeResolver {

    public OutboxEventType resolve(DomainEvent event) {

        if (event instanceof CategoryCreatedEvent) {
            return OutboxEventType.CATEGORY_CREATED;
        }

        if (event instanceof CategoryUpdatedEvent) {
            return OutboxEventType.CATEGORY_UPDATED;
        }

        if (event instanceof CategoryDeletedEvent) {
            return OutboxEventType.CATEGORY_DELETED;
        }

        if (event instanceof ServiceItemCreatedEvent) {
            return OutboxEventType.SERVICE_ITEM_CREATED;
        }

        if (event instanceof ServiceItemUpdatedEvent) {
            return OutboxEventType.SERVICE_ITEM_UPDATED;
        }

        if (event instanceof ServiceItemDeletedEvent) {
            return OutboxEventType.SERVICE_ITEM_DELETED;
        }

        if (event instanceof SkillCreatedEvent) {
            return OutboxEventType.SKILL_CREATED;
        }

        if (event instanceof SkillUpdatedEvent) {
            return OutboxEventType.SKILL_UPDATED;
        }

        if (event instanceof SkillDeletedEvent) {
            return OutboxEventType.SKILL_DELETED;
        }

        if (event instanceof SkillServiceMappingCreatedEvent) {
            return OutboxEventType.SKILL_SERVICE_MAPPING_CREATED;
        }

        if (event instanceof SkillServiceMappingUpdatedEvent) {
            return OutboxEventType.SKILL_SERVICE_MAPPING_UPDATED;
        }

        if (event instanceof SkillServiceMappingDeletedEvent) {
            return OutboxEventType.SKILL_SERVICE_MAPPING_DELETED;
        }

        if (event instanceof ServiceQualificationRuleUpdatedEvent) {
            return OutboxEventType.SERVICE_QUALIFICATION_RULE_UPDATED;
        }

        if (event instanceof ProviderSkillProposalReviewedEvent) {
            return OutboxEventType.PROVIDER_SKILL_PROPOSAL_REVIEWED;
        }

        throw new IllegalArgumentException(
                "Unsupported catalog domain event: "
                        + event.getClass().getName()
        );
    }
}