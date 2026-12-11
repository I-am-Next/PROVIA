package com.pm.providerservice.domain;

import jakarta.persistence.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(
        name = "provider_qualifications",
        indexes = {
                @Index(
                        name = "idx_provider_qualifications_provider_profile_id",
                        columnList = "provider_profile_id"
                )
        }
)
public class ProviderQualification {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "provider_profile_id", nullable = false)
    private ProviderProfile providerProfile;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(nullable = false, length = 255)
    private String institution;

    @Column(name = "field_of_study", length = 255)
    private String fieldOfStudy;

    @Column(name = "date_awarded")
    private LocalDate dateAwarded;

    @Column(name = "evidence_media_id")
    private UUID evidenceMediaId;

    @Enumerated(EnumType.STRING)
    @Column(name = "verification_status", nullable = false, length = 30)
    private CredentialVerificationStatus verificationStatus;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ProviderQualification() {
        // JPA
    }

    public ProviderQualification(
            ProviderProfile providerProfile,
            String title,
            String institution,
            String fieldOfStudy,
            LocalDate dateAwarded,
            UUID evidenceMediaId
    ) {
        this.providerProfile = providerProfile;
        this.title = title;
        this.institution = institution;
        this.fieldOfStudy = fieldOfStudy;
        this.dateAwarded = dateAwarded;
        this.evidenceMediaId = evidenceMediaId;
        this.verificationStatus = determineInitialStatus(evidenceMediaId);
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public void updateDetails(
            String title,
            String institution,
            String fieldOfStudy,
            LocalDate dateAwarded,
            UUID evidenceMediaId
    ) {
        this.title = title;
        this.institution = institution;
        this.fieldOfStudy = fieldOfStudy;
        this.dateAwarded = dateAwarded;
        this.evidenceMediaId = evidenceMediaId;

        resetVerificationStatus();
        this.updatedAt = Instant.now();
    }

    public void markVerified() {
        requireEvidence();
        this.verificationStatus = CredentialVerificationStatus.VERIFIED;
        this.updatedAt = Instant.now();
    }

    public void reject() {
        requireEvidence();
        this.verificationStatus = CredentialVerificationStatus.REJECTED;
        this.updatedAt = Instant.now();
    }

    private void resetVerificationStatus() {
        this.verificationStatus = determineInitialStatus(evidenceMediaId);
    }

    private CredentialVerificationStatus determineInitialStatus(
            UUID evidenceMediaId
    ) {
        return evidenceMediaId == null
                ? CredentialVerificationStatus.NOT_SUBMITTED
                : CredentialVerificationStatus.PENDING;
    }

    private void requireEvidence() {
        if (evidenceMediaId == null) {
            throw new IllegalStateException(
                    "Credential evidence is required for verification"
            );
        }
    }

    public UUID getId() {
        return id;
    }

    public ProviderProfile getProviderProfile() {
        return providerProfile;
    }

    public String getTitle() {
        return title;
    }

    public String getInstitution() {
        return institution;
    }

    public String getFieldOfStudy() {
        return fieldOfStudy;
    }

    public LocalDate getDateAwarded() {
        return dateAwarded;
    }

    public UUID getEvidenceMediaId() {
        return evidenceMediaId;
    }

    public CredentialVerificationStatus getVerificationStatus() {
        return verificationStatus;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}