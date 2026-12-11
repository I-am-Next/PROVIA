
package com.pm.providerservice.domain;

import jakarta.persistence.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(
        name = "provider_skill_assessments",
        indexes = {
                @Index(
                        name = "idx_skill_assessments_provider_profile_id",
                        columnList = "provider_profile_id"
                ),
                @Index(
                        name = "idx_skill_assessments_status",
                        columnList = "status"
                ),
                @Index(
                        name = "idx_skill_assessments_assessor_user_id",
                        columnList = "assessor_user_id"
                )
        }
)
public class ProviderSkillAssessment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "provider_profile_id", nullable = false)
    private ProviderProfile providerProfile;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "previous_assessment_id")
    private ProviderSkillAssessment previousAssessment;

    @Enumerated(EnumType.STRING)
    @Column(name = "assessment_type", nullable = false, length = 40)
    private SkillAssessmentType assessmentType;

    @Enumerated(EnumType.STRING)
    @Column(name = "outcome", length = 40)
    private SkillAssessmentOutcome outcome;

    /*
     * Legacy snapshot retained for existing records,
     * tests and event consumers.
     */
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(
            name = "provider_assessment_skills",
            joinColumns = @JoinColumn(name = "assessment_id")
    )
    @Column(name = "skill_name", nullable = false, length = 150)
    @OrderColumn(name = "skill_order")
    private List<String> assessedSkills = new ArrayList<>();

    /*
     * New relationship to the provider's registered skills.
     *
     * The ProviderSkill ID is different from the catalogue
     * skill ID stored inside ProviderSkill.
     */
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "provider_assessment_provider_skills",
            joinColumns = @JoinColumn(name = "assessment_id"),
            inverseJoinColumns = @JoinColumn(name = "provider_skill_id")
    )
    private List<ProviderSkill> providerSkills = new ArrayList<>();

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(
            name = "provider_assessment_evidence",
            joinColumns = @JoinColumn(name = "assessment_id")
    )
    @Column(name = "media_id", nullable = false)
    private List<UUID> evidenceMediaIds = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private SkillAssessmentStatus status;

    @Column(name = "assessor_user_id", length = 150)
    private String assessorUserId;

    @Column(name = "scheduled_at")
    private Instant scheduledAt;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "assessment_notes", length = 4000)
    private String assessmentNotes;

    @Column(name = "reassessment_due_date")
    private LocalDate reassessmentDueDate;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    protected ProviderSkillAssessment() {
    }

    /*
     * Legacy constructor.
     * Retained for existing tests and historical records.
     */
    public ProviderSkillAssessment(
            ProviderProfile providerProfile,
            SkillAssessmentType assessmentType,
            List<String> assessedSkills
    ) {
        this(providerProfile, assessmentType, assessedSkills, null);
    }

    /*
     * Legacy constructor supporting reassessment.
     */
    public ProviderSkillAssessment(
            ProviderProfile providerProfile,
            SkillAssessmentType assessmentType,
            List<String> assessedSkills,
            ProviderSkillAssessment previousAssessment
    ) {
        initialize(providerProfile, assessmentType);

        this.assessedSkills = validateSkills(assessedSkills);

        if (previousAssessment != null) {
            validatePreviousAssessment(previousAssessment);
            this.previousAssessment = previousAssessment;
        }
    }

    /*
     * New constructor is private because Java type erasure
     * prevents overloading solely on List<String> versus
     * List<ProviderSkill>.
     */
    private ProviderSkillAssessment(
            ProviderProfile providerProfile,
            SkillAssessmentType assessmentType,
            List<ProviderSkill> providerSkills,
            ProviderSkillAssessment previousAssessment,
            boolean providerSkillBased
    ) {
        initialize(providerProfile, assessmentType);

        if (!providerSkillBased) {
            throw new IllegalArgumentException(
                    "Provider skill assessment requires provider skills"
            );
        }

        this.providerSkills = validateProviderSkills(
                providerProfile,
                providerSkills
        );

        if (previousAssessment != null) {
            validatePreviousAssessment(previousAssessment);
            this.previousAssessment = previousAssessment;
        }
    }

    /*
     * Preferred factory for new ID-based assessments.
     */
    public static ProviderSkillAssessment forProviderSkills(
            ProviderProfile providerProfile,
            SkillAssessmentType assessmentType,
            List<ProviderSkill> providerSkills
    ) {
        return forProviderSkills(
                providerProfile,
                assessmentType,
                providerSkills,
                null
        );
    }

    /*
     * Factory supporting reassessment.
     */
    public static ProviderSkillAssessment forProviderSkills(
            ProviderProfile providerProfile,
            SkillAssessmentType assessmentType,
            List<ProviderSkill> providerSkills,
            ProviderSkillAssessment previousAssessment
    ) {
        return new ProviderSkillAssessment(
                providerProfile,
                assessmentType,
                providerSkills,
                previousAssessment,
                true
        );
    }

    private void initialize(
            ProviderProfile providerProfile,
            SkillAssessmentType assessmentType
    ) {
        if (providerProfile == null) {
            throw new IllegalArgumentException(
                    "Provider profile is required"
            );
        }

        if (assessmentType == null) {
            throw new IllegalArgumentException(
                    "Assessment type is required"
            );
        }

        this.providerProfile = providerProfile;
        this.assessmentType = assessmentType;
        this.status = SkillAssessmentStatus.PENDING_SCHEDULING;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public void schedule(
            String assessorUserId,
            Instant scheduledAt
    ) {
        requireStatus(SkillAssessmentStatus.PENDING_SCHEDULING);

        if (assessorUserId == null || assessorUserId.isBlank()) {
            throw new IllegalArgumentException(
                    "Assessor user ID is required"
            );
        }

        if (scheduledAt == null || !scheduledAt.isAfter(Instant.now())) {
            throw new IllegalArgumentException(
                    "Assessment schedule must be in the future"
            );
        }

        this.assessorUserId = assessorUserId;
        this.scheduledAt = scheduledAt;
        this.status = SkillAssessmentStatus.SCHEDULED;

        touch();
    }

    public void start() {
        requireStatus(SkillAssessmentStatus.SCHEDULED);

        this.startedAt = Instant.now();
        this.status = SkillAssessmentStatus.IN_PROGRESS;

        touch();
    }

    public void markVerified(
            String assessmentNotes,
            List<UUID> evidenceMediaIds
    ) {
        completeAssessment(
                SkillAssessmentStatus.VERIFIED,
                SkillAssessmentOutcome.PASS,
                assessmentNotes,
                evidenceMediaIds,
                null
        );
    }

    public void reject(
            String assessmentNotes,
            List<UUID> evidenceMediaIds
    ) {
        completeAssessment(
                SkillAssessmentStatus.REJECTED,
                SkillAssessmentOutcome.FAIL,
                assessmentNotes,
                evidenceMediaIds,
                null
        );
    }

    public void requireReassessment(
            String assessmentNotes,
            List<UUID> evidenceMediaIds,
            LocalDate reassessmentDueDate
    ) {
        if (reassessmentDueDate != null
                && reassessmentDueDate.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "Reassessment date cannot be in the past"
            );
        }

        completeAssessment(
                SkillAssessmentStatus.REASSESSMENT_REQUIRED,
                SkillAssessmentOutcome.NEEDS_REASSESSMENT,
                assessmentNotes,
                evidenceMediaIds,
                reassessmentDueDate
        );
    }

    private void completeAssessment(
            SkillAssessmentStatus finalStatus,
            SkillAssessmentOutcome finalOutcome,
            String notes,
            List<UUID> evidence,
            LocalDate reassessmentDate
    ) {
        requireStatus(SkillAssessmentStatus.IN_PROGRESS);

        if (notes == null || notes.isBlank()) {
            throw new IllegalArgumentException(
                    "Assessment notes are required"
            );
        }

        this.status = finalStatus;
        this.outcome = finalOutcome;
        this.assessmentNotes = notes.trim();
        this.evidenceMediaIds = validateEvidence(evidence);
        this.completedAt = Instant.now();
        this.reassessmentDueDate = reassessmentDate;

        touch();
    }

    private List<ProviderSkill> validateProviderSkills(
            ProviderProfile profile,
            List<ProviderSkill> skills
    ) {
        if (skills == null || skills.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one provider skill must be assessed"
            );
        }

        Set<UUID> uniqueIds = new LinkedHashSet<>();
        List<ProviderSkill> validated = new ArrayList<>();

        for (ProviderSkill skill : skills) {
            if (skill == null || skill.getId() == null) {
                throw new IllegalArgumentException(
                        "Every assessed provider skill must be persisted"
                );
            }

            if (skill.getProviderProfile() == null
                    || skill.getProviderProfile().getId() == null
                    || !profile.getId().equals(
                    skill.getProviderProfile().getId()
            )) {
                throw new IllegalArgumentException(
                        "Assessed skill must belong to this provider"
                );
            }

            if (skill.getSkillId() == null) {
                throw new IllegalArgumentException(
                        "Proposed skills must be approved by the catalogue before assessment"
                );
            }

            ProviderSkillStatus skillStatus = skill.getStatus();

            if (skillStatus == ProviderSkillStatus.PROPOSED
                    || skillStatus == ProviderSkillStatus.CATALOG_REJECTED
                    || skillStatus == ProviderSkillStatus.SUSPENDED
                    || skillStatus == ProviderSkillStatus.REVOKED) {
                throw new IllegalArgumentException(
                        "This provider skill cannot be assessed in its current status"
                );
            }

            if (!uniqueIds.add(skill.getId())) {
                throw new IllegalArgumentException(
                        "Duplicate provider skills are not allowed"
                );
            }

            validated.add(skill);
        }

        return validated;
    }

    private List<String> validateSkills(List<String> skills) {
        if (skills == null || skills.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one skill must be assessed"
            );
        }

        Set<String> unique = new LinkedHashSet<>();

        for (String skill : skills) {
            if (skill == null || skill.isBlank()) {
                throw new IllegalArgumentException(
                        "Assessed skill cannot be blank"
                );
            }

            String normalized = skill.trim();

            if (normalized.length() > 150) {
                throw new IllegalArgumentException(
                        "Skill name cannot exceed 150 characters"
                );
            }

            unique.add(normalized);
        }

        if (unique.size() != skills.size()) {
            throw new IllegalArgumentException(
                    "Duplicate assessed skills are not allowed"
            );
        }

        return new ArrayList<>(unique);
    }

    private List<UUID> validateEvidence(List<UUID> evidence) {
        if (evidence == null || evidence.isEmpty()) {
            return new ArrayList<>();
        }

        if (evidence.contains(null)) {
            throw new IllegalArgumentException(
                    "Evidence media ID cannot be null"
            );
        }

        return new ArrayList<>(
                new LinkedHashSet<>(evidence)
        );
    }

    private void validatePreviousAssessment(
            ProviderSkillAssessment previous
    ) {
        if (previous.getId() == null) {
            throw new IllegalArgumentException(
                    "Previous assessment must already be persisted"
            );
        }

        if (!providerProfile.getId().equals(
                previous.getProviderProfile().getId()
        )) {
            throw new IllegalArgumentException(
                    "Previous assessment must belong to the same provider"
            );
        }

        if (previous.getStatus()
                != SkillAssessmentStatus.REASSESSMENT_REQUIRED) {
            throw new IllegalArgumentException(
                    "Previous assessment must require reassessment"
            );
        }

        if (previous.getOutcome()
                != SkillAssessmentOutcome.NEEDS_REASSESSMENT) {
            throw new IllegalArgumentException(
                    "Previous assessment must have a reassessment outcome"
            );
        }
    }

    private void requireStatus(SkillAssessmentStatus expected) {
        if (status != expected) {
            throw new IllegalStateException(
                    "Assessment cannot perform this operation while status is "
                            + status
            );
        }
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

    public ProviderSkillAssessment getPreviousAssessment() {
        return previousAssessment;
    }

    public SkillAssessmentType getAssessmentType() {
        return assessmentType;
    }

    public SkillAssessmentOutcome getOutcome() {
        return outcome;
    }

    public List<String> getAssessedSkills() {
        return List.copyOf(assessedSkills);
    }

    public List<ProviderSkill> getProviderSkills() {
        return List.copyOf(providerSkills);
    }

    public List<UUID> getEvidenceMediaIds() {
        return List.copyOf(evidenceMediaIds);
    }

    public SkillAssessmentStatus getStatus() {
        return status;
    }

    public String getAssessorUserId() {
        return assessorUserId;
    }

    public Instant getScheduledAt() {
        return scheduledAt;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public String getAssessmentNotes() {
        return assessmentNotes;
    }

    public LocalDate getReassessmentDueDate() {
        return reassessmentDueDate;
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
