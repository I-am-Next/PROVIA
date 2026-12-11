package com.pm.contracts.catalog;

import com.pm.contracts.common.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record SkillDeletedEvent(
        UUID eventId,
        int eventVersion,
        Instant occurredAt,
        UUID skillId
) implements DomainEvent {

    @Override
    public String eventType() {
        return "SKILL_DELETED";
    }

    @Override
    public UUID aggregateId() {
        return skillId;
    }

    @Override
    public String aggregateType() {
        return "SKILL";
    }
}