package com.pm.contracts.catalog;

import com.pm.contracts.common.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record SkillUpdatedEvent(
        UUID eventId,
        int eventVersion,
        Instant occurredAt,
        UUID skillId,
        UUID categoryId,
        String name,
        String description,
        boolean active
) implements DomainEvent {

    @Override
    public String eventType() {
        return "SKILL_UPDATED";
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