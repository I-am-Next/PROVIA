package com.pm.providerservice.domain;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "provider_skills",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_provider_skills_provider_skill",
                columnNames = {"provider_profile_id", "skill_id"}
        ),
        indexes = {
                @Index(name = "idx_provider_skills_category_id", columnList = "category_id"),
                @Index(name = "idx_provider_skills_skill_id", columnList = "skill_id"),
                @Index(name = "idx_provider_skills_status", columnList = "status")
        }
)
public class ProviderSkill {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "provider_profile_id", nullable = false)
    private ProviderProfile providerProfile;

    @Column(name = "category_id", nullable = false)
    private UUID categoryId;

    @Column(name = "skill_id")
    private UUID skillId;

    @Column(name = "proposed_skill_name", length = 150)
    private String proposedSkillName;

    @Column(name = "description", length = 1000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private ProviderSkillStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(nullable = false)
    private Long version;

    protected ProviderSkill() {
        // JPA
    }

    private ProviderSkill(
            ProviderProfile providerProfile,
            UUID categoryId,
            UUID skillId,
            String proposedSkillName,
            String description,
            ProviderSkillStatus status
    ) {
        if (providerProfile == null) {
            throw new IllegalArgumentException("Provider profile is required");
        }
        if (categoryId == null) {
            throw new IllegalArgumentException("Skill category is required");
        }

        boolean hasCanonicalSkill = skillId != null;
        boolean hasProposal =
                proposedSkillName != null && !proposedSkillName.isBlank();

        if (hasCanonicalSkill == hasProposal) {
            throw new IllegalArgumentException(
                    "Provide exactly one of an existing skill ID or a proposed skill name"
            );
        }

        this.providerProfile = providerProfile;
        this.categoryId = categoryId;
        this.skillId = skillId;
        this.proposedSkillName =
                hasProposal ? proposedSkillName.trim() : null;
        this.description = normalizeDescription(description);
        this.status = status;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public static ProviderSkill registered(
            ProviderProfile providerProfile,
            UUID categoryId,
            UUID skillId,
            String description
    ) {
        if (skillId == null) {
            throw new IllegalArgumentException("Catalogue skill ID is required");
        }

        return new ProviderSkill(
                providerProfile,
                categoryId,
                skillId,
                null,
                description,
                ProviderSkillStatus.PENDING_VERIFICATION
        );
    }

    public static ProviderSkill proposed(
            ProviderProfile providerProfile,
            UUID categoryId,
            String proposedSkillName,
            String description
    ) {
        if (proposedSkillName == null || proposedSkillName.isBlank()) {
            throw new IllegalArgumentException("Proposed skill name is required");
        }

        if (proposedSkillName.trim().length() > 150) {
            throw new IllegalArgumentException(
                    "Proposed skill name cannot exceed 150 characters"
            );
        }

        return new ProviderSkill(
                providerProfile,
                categoryId,
                null,
                proposedSkillName,
                description,
                ProviderSkillStatus.PROPOSED
        );
    }

    public void approveProposal(UUID canonicalSkillId) {
        if (status != ProviderSkillStatus.PROPOSED) {
            throw new IllegalStateException(
                    "Only proposed skills can be approved"
            );
        }

        if (canonicalSkillId == null) {
            throw new IllegalArgumentException("Canonical skill ID is required");
        }

        this.skillId = canonicalSkillId;
        this.proposedSkillName = null;
        this.status = ProviderSkillStatus.CATALOG_APPROVED;
        touch();
    }

    public void rejectProposal() {
        if (status != ProviderSkillStatus.PROPOSED) {
            throw new IllegalStateException(
                    "Only proposed skills can be rejected"
            );
        }

        this.status = ProviderSkillStatus.CATALOG_REJECTED;
        touch();
    }
    public void applyCatalogDecision(
            UUID canonicalSkillId,
            boolean approved
    ) {
        if (status == ProviderSkillStatus.CATALOG_APPROVED
                || status == ProviderSkillStatus.CATALOG_REJECTED) {

            if (approved
                    && status == ProviderSkillStatus.CATALOG_APPROVED
                    && skillId != null
                    && skillId.equals(canonicalSkillId)) {
                return;
            }

            if (!approved
                    && status == ProviderSkillStatus.CATALOG_REJECTED) {
                return;
            }

            throw new IllegalStateException(
                    "Conflicting catalogue decision for provider skill"
            );
        }

        if (status != ProviderSkillStatus.PROPOSED) {
            throw new IllegalStateException(
                    "Provider skill is not awaiting catalogue review"
            );
        }

        if (approved) {
            approveProposal(canonicalSkillId);
        } else {
            rejectProposal();
        }
    }

    public void updateVerificationStatus(ProviderSkillStatus newStatus) {
        if (newStatus == null) {
            throw new IllegalArgumentException("Skill status is required");
        }

        if (newStatus == ProviderSkillStatus.PROPOSED
                || newStatus == ProviderSkillStatus.CATALOG_APPROVED
                || newStatus == ProviderSkillStatus.CATALOG_REJECTED) {
            throw new IllegalArgumentException(
                    "Catalogue proposal statuses cannot be set as verification outcomes"
            );
        }

        if (skillId == null) {
            throw new IllegalStateException(
                    "A skill must be approved by the catalogue before verification"
            );
        }

        this.status = newStatus;
        touch();
    }

    private static String normalizeDescription(String description) {
        if (description == null || description.isBlank()) {
            return null;
        }

        String normalized = description.trim();

        if (normalized.length() > 1000) {
            throw new IllegalArgumentException(
                    "Skill description cannot exceed 1000 characters"
            );
        }

        return normalized;
    }

    private void touch() {
        this.updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public ProviderProfile getProviderProfile() {
        return providerProfile;
    }

    public UUID getCategoryId() {
        return categoryId;
    }

    public UUID getSkillId() {
        return skillId;
    }

    public String getProposedSkillName() {
        return proposedSkillName;
    }

    public String getDescription() {
        return description;
    }

    public ProviderSkillStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Long getVersion() {
        return version;
    }
}