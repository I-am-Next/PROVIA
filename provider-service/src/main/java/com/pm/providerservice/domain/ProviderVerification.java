package com.pm.providerservice.domain;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "provider_verifications",
        indexes = {
                @Index(
                        name = "idx_provider_verifications_provider",
                        columnList = "provider_profile_id, submitted_at"
                ),
                @Index(
                        name = "idx_provider_verifications_status",
                        columnList = "status"
                )
        }
)
public class ProviderVerification {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "provider_profile_id", nullable = false)
    private ProviderProfile providerProfile;

    @Column(name = "identity_document_media_id", nullable = false, length = 255)
    private String identityDocumentMediaId;

    @Column(name = "proof_of_address_media_id", nullable = false, length = 255)
    private String proofOfAddressMediaId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private ProviderVerificationStatus status;

    @Column(name = "submitted_at", nullable = false, updatable = false)
    private Instant submittedAt;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "reviewed_by")
    private String reviewedBy;

    @Column(name = "review_note", length = 2000)
    private String reviewNote;

    @Version
    @Column(nullable = false)
    private Long version;

    protected ProviderVerification() {
        // JPA
    }

    private ProviderVerification(
            ProviderProfile providerProfile,
            String identityDocumentMediaId,
            String proofOfAddressMediaId
    ) {
        if (providerProfile == null) {
            throw new IllegalArgumentException("Provider profile is required");
        }

        this.providerProfile = providerProfile;
        this.identityDocumentMediaId =
                requireMediaId(identityDocumentMediaId, "Identity document");
        this.proofOfAddressMediaId =
                requireMediaId(proofOfAddressMediaId, "Proof of address");

        this.status = ProviderVerificationStatus.PENDING_REVIEW;
        this.submittedAt = Instant.now();
    }

    public static ProviderVerification submit(
            ProviderProfile providerProfile,
            String identityDocumentMediaId,
            String proofOfAddressMediaId
    ) {
        return new ProviderVerification(
                providerProfile,
                identityDocumentMediaId,
                proofOfAddressMediaId
        );
    }

    public void approve(String reviewerId, String note) {
        requirePendingReview();
        this.status = ProviderVerificationStatus.VERIFIED;
        recordReview(reviewerId, note);
    }

    public void reject(String reviewerId, String note) {
        requirePendingReview();
        this.status = ProviderVerificationStatus.REJECTED;
        recordReview(reviewerId, note);
    }

    public void requestResubmission(String reviewerId, String note) {
        requirePendingReview();
        this.status = ProviderVerificationStatus.RESUBMISSION_REQUIRED;
        recordReview(reviewerId, note);
    }

    private void requirePendingReview() {
        if (status != ProviderVerificationStatus.PENDING_REVIEW) {
            throw new IllegalStateException(
                    "Only pending verification submissions can be reviewed"
            );
        }
    }

    private void recordReview(String reviewerId, String note) {
        if (reviewerId == null || reviewerId.isBlank()) {
            throw new IllegalArgumentException("Reviewer identity is required");
        }

        if (note != null && note.length() > 2000) {
            throw new IllegalArgumentException(
                    "Review note cannot exceed 2000 characters"
            );
        }

        this.reviewedBy = reviewerId;
        this.reviewNote = note == null || note.isBlank() ? null : note.trim();
        this.reviewedAt = Instant.now();
    }

    private static String requireMediaId(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " media ID is required");
        }

        String normalized = value.trim();

        if (normalized.length() > 255) {
            throw new IllegalArgumentException(
                    field + " media ID is too long"
            );
        }

        return normalized;
    }

    public void suspend(String reviewerId, String note) {
        if (status != ProviderVerificationStatus.VERIFIED) {
            throw new IllegalStateException(
                    "Only verified providers can have their verification suspended"
            );
        }

        this.status = ProviderVerificationStatus.SUSPENDED;
        recordReview(reviewerId, note);
    }

    public void reinstate(String reviewerId, String note) {
        if (status != ProviderVerificationStatus.SUSPENDED) {
            throw new IllegalStateException(
                    "Only suspended verification can be reinstated"
            );
        }

        this.status = ProviderVerificationStatus.VERIFIED;
        recordReview(reviewerId, note);
    }

    public UUID getId() {
        return id;
    }

    public ProviderProfile getProviderProfile() {
        return providerProfile;
    }

    public String getIdentityDocumentMediaId() {
        return identityDocumentMediaId;
    }

    public String getProofOfAddressMediaId() {
        return proofOfAddressMediaId;
    }

    public ProviderVerificationStatus getStatus() {
        return status;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }

    public String getReviewedBy() {
        return reviewedBy;
    }

    public String getReviewNote() {
        return reviewNote;
    }

    public Long getVersion() {
        return version;
    }
}