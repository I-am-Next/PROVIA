package com.pm.servicecatalog.domain.model;

import jakarta.persistence.*;

import java.util.UUID;

@Entity
@Table(
        name = "provider_skill_proposals",
        indexes = {
                @Index(
                        name = "idx_skill_proposals_status_created",
                        columnList = "status, created_at"
                ),
                @Index(
                        name = "idx_skill_proposals_provider",
                        columnList = "provider_id"
                ),
                @Index(
                        name = "idx_skill_proposals_category",
                        columnList = "category_id"
                )
        }
)
public class ProviderSkillProposal extends BaseEntity {

    @Id
    @Column(name = "proposal_id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "source_event_id", nullable = false, unique = true)
    private UUID sourceEventId;

    @Column(name = "provider_id", nullable = false)
    private UUID providerId;

    @Column(name = "category_id", nullable = false)
    private UUID categoryId;

    @Column(name = "proposed_skill_name", nullable = false, length = 150)
    private String proposedSkillName;

    @Column(length = 1000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ProviderSkillProposalStatus status;

    @Column(name = "canonical_skill_id")
    private UUID canonicalSkillId;

    @Column(name = "reviewer_user_id")
    private String reviewerUserId;

    @Column(name = "review_note", length = 1000)
    private String reviewNote;

    protected ProviderSkillProposal() {
    }

    private ProviderSkillProposal(
            UUID proposalId,
            UUID sourceEventId,
            UUID providerId,
            UUID categoryId,
            String proposedSkillName,
            String description
    ) {
        this.id = requireId(proposalId, "Proposal ID");
        this.sourceEventId = requireId(sourceEventId, "Source event ID");
        this.providerId = requireId(providerId, "Provider ID");
        this.categoryId = requireId(categoryId, "Category ID");

        if (proposedSkillName == null || proposedSkillName.isBlank()) {
            throw new IllegalArgumentException(
                    "Proposed skill name cannot be empty"
            );
        }

        this.proposedSkillName = proposedSkillName.trim();
        this.description = description;
        this.status = ProviderSkillProposalStatus.PENDING_REVIEW;
    }

    public static ProviderSkillProposal submit(
            UUID proposalId,
            UUID sourceEventId,
            UUID providerId,
            UUID categoryId,
            String proposedSkillName,
            String description
    ) {
        return new ProviderSkillProposal(
                proposalId,
                sourceEventId,
                providerId,
                categoryId,
                proposedSkillName,
                description
        );
    }

    public void approve(
            UUID canonicalSkillId,
            String reviewerUserId,
            String reviewNote
    ) {
        ensurePendingReview();
        this.canonicalSkillId = requireId(
                canonicalSkillId,
                "Canonical skill ID"
        );
        this.reviewerUserId = requireReviewer(reviewerUserId);
        this.reviewNote = normalizeNote(reviewNote);
        this.status = ProviderSkillProposalStatus.APPROVED;
    }

    public void reject(String reviewerUserId, String reviewNote) {
        ensurePendingReview();
        this.reviewerUserId = requireReviewer(reviewerUserId);
        this.reviewNote = normalizeNote(reviewNote);
        this.status = ProviderSkillProposalStatus.REJECTED;
    }

    public void markDuplicate(
            UUID canonicalSkillId,
            String reviewerUserId,
            String reviewNote
    ) {
        ensurePendingReview();
        this.canonicalSkillId = requireId(
                canonicalSkillId,
                "Canonical skill ID"
        );
        this.reviewerUserId = requireReviewer(reviewerUserId);
        this.reviewNote = normalizeNote(reviewNote);
        this.status = ProviderSkillProposalStatus.DUPLICATE;
    }

    private void ensurePendingReview() {
        if (status != ProviderSkillProposalStatus.PENDING_REVIEW) {
            throw new IllegalStateException(
                    "Only pending proposals can be reviewed"
            );
        }
    }

    private static UUID requireId(UUID value, String field) {
        if (value == null) {
            throw new IllegalArgumentException(field + " is required");
        }
        return value;
    }

    private static String requireReviewer(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Reviewer user ID is required");
        }
        return value.trim();
    }

    private static String normalizeNote(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public UUID getId() { return id; }
    public UUID getSourceEventId() { return sourceEventId; }
    public UUID getProviderId() { return providerId; }
    public UUID getCategoryId() { return categoryId; }
    public String getProposedSkillName() { return proposedSkillName; }
    public String getDescription() { return description; }
    public ProviderSkillProposalStatus getStatus() { return status; }
    public UUID getCanonicalSkillId() { return canonicalSkillId; }
    public String getReviewerUserId() { return reviewerUserId; }
    public String getReviewNote() { return reviewNote; }
}