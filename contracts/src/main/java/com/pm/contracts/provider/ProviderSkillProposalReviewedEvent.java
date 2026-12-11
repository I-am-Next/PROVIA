package com.pm.contracts.provider;

import com.pm.contracts.common.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record ProviderSkillProposalReviewedEvent(
        UUID eventId,
        int eventVersion,
        Instant occurredAt,
        UUID proposalId,
        UUID providerId,
        UUID categoryId,
        String proposedSkillName,
        SkillProposalStatus status,
        UUID canonicalSkillId,
        String reviewerUserId,
        String reviewNote
) implements DomainEvent {

    @Override
    public String eventType() {
        return "PROVIDER_SKILL_PROPOSAL_REVIEWED";
    }

    @Override
    public UUID aggregateId() {
        return proposalId;
    }

    @Override
    public String aggregateType() {
        return "PROVIDER_SKILL_PROPOSAL";
    }
}