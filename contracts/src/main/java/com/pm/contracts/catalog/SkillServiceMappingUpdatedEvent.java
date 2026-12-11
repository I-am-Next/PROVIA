package com.pm.contracts.catalog;

import com.pm.contracts.common.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record SkillServiceMappingUpdatedEvent(
        UUID eventId,
        int eventVersion,
        Instant occurredAt,
        UUID mappingId,
        UUID skillId,
        UUID serviceItemId,
        boolean active
) implements DomainEvent {

    @Override
    public String eventType() {
        return "SKILL_SERVICE_MAPPING_UPDATED";
    }

    @Override
    public UUID aggregateId() {
        return mappingId;
    }

    @Override
    public String aggregateType() {
        return "SKILL_SERVICE_MAPPING";
    }
}