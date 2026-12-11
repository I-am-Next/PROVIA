package com.pm.contracts.catalog;

import com.pm.contracts.common.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record ServiceQualificationRuleUpdatedEvent(
        UUID eventId,
        int eventVersion,
        Instant occurredAt,
        UUID serviceItemId,
        ServiceQualificationRuleType qualificationRule
) implements DomainEvent {

    @Override
    public String eventType() {
        return "SERVICE_QUALIFICATION_RULE_UPDATED";
    }

    @Override
    public UUID aggregateId() {
        return serviceItemId;
    }

    @Override
    public String aggregateType() {
        return "SERVICE_ITEM";
    }
}