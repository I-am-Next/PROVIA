package com.pm.notificationservice.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "admin_invitation_email_deliveries",
        indexes = {
                @Index(
                        name = "idx_admin_invitation_delivery_status_next_attempt",
                        columnList = "status, next_attempt_at"
                ),
                @Index(
                        name = "idx_admin_invitation_delivery_claimed_at",
                        columnList = "status, claimed_at"
                )
        }
)
public class AdminInvitationEmailDelivery {

    @Id
    @Column(name = "event_id", nullable = false, updatable = false)
    private UUID eventId;

    @Column(name = "invitation_id", nullable = false)
    private UUID invitationId;

    @Column(name = "recipient_email", nullable = false, length = 320)
    private String recipientEmail;

    @Column(name = "recipient_name", nullable = false, length = 200)
    private String recipientName;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "encrypted_token", columnDefinition = "TEXT")
    private String encryptedToken;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AdminInvitationDeliveryStatus status;

    @Column(name = "attempt_count", nullable = false)
    private int attemptCount;

    @Column(name = "next_attempt_at", nullable = false)
    private Instant nextAttemptAt;

    @Column(name = "claimed_at")
    private Instant claimedAt;

    @Column(name = "submitted_at")
    private Instant submittedAt;

    @Column(name = "last_error", length = 4000)
    private String lastError;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected AdminInvitationEmailDelivery() {
    }

    private AdminInvitationEmailDelivery(
            UUID eventId,
            UUID invitationId,
            String recipientEmail,
            String recipientName,
            Instant expiresAt,
            String encryptedToken,
            Instant now
    ) {
        this.eventId = eventId;
        this.invitationId = invitationId;
        this.recipientEmail = recipientEmail;
        this.recipientName = recipientName;
        this.expiresAt = expiresAt;
        this.encryptedToken = encryptedToken;
        this.status = AdminInvitationDeliveryStatus.PENDING;
        this.attemptCount = 0;
        this.nextAttemptAt = now;
        this.createdAt = now;
    }

    public static AdminInvitationEmailDelivery create(
            UUID eventId,
            UUID invitationId,
            String recipientEmail,
            String recipientName,
            Instant expiresAt,
            String encryptedToken
    ) {
        return new AdminInvitationEmailDelivery(
                eventId,
                invitationId,
                recipientEmail,
                recipientName,
                expiresAt,
                encryptedToken,
                Instant.now()
        );
    }

    public void markProcessing(Instant now) {
        if (status != AdminInvitationDeliveryStatus.PENDING) {
            throw new IllegalStateException(
                    "Only pending invitation deliveries can be claimed."
            );
        }

        this.status = AdminInvitationDeliveryStatus.PROCESSING;
        this.claimedAt = now;
    }

    public void markAcceptedByProvider(Instant now) {
        if (status == AdminInvitationDeliveryStatus.CANCELLED) {
            return;
        }

        this.status = AdminInvitationDeliveryStatus.ACCEPTED_BY_PROVIDER;
        this.submittedAt = now;
        this.claimedAt = null;
        this.lastError = null;
        this.encryptedToken = null;
    }

    public void markExpired() {
        if (status == AdminInvitationDeliveryStatus.CANCELLED) {
            return;
        }

        this.status = AdminInvitationDeliveryStatus.EXPIRED;
        this.claimedAt = null;
        this.encryptedToken = null;
        this.lastError = "Invitation expired before email submission.";
    }

    public void markCancelled() {
        if (status == AdminInvitationDeliveryStatus.ACCEPTED_BY_PROVIDER
                || status == AdminInvitationDeliveryStatus.EXPIRED
                || status == AdminInvitationDeliveryStatus.FAILED
                || status == AdminInvitationDeliveryStatus.CANCELLED) {
            return;
        }

        this.status = AdminInvitationDeliveryStatus.CANCELLED;
        this.claimedAt = null;
        this.encryptedToken = null;
        this.lastError = "Invitation was revoked before email submission.";
    }

    public void scheduleRetry(
            String error,
            Instant nextAttempt,
            int maxAttempts
    ) {
        if (status == AdminInvitationDeliveryStatus.CANCELLED) {
            return;
        }

        this.attemptCount++;
        this.lastError = truncate(error);
        this.claimedAt = null;

        if (this.attemptCount >= maxAttempts) {
            markPermanentlyFailed(error);
            return;
        }

        this.status = AdminInvitationDeliveryStatus.PENDING;
        this.nextAttemptAt = nextAttempt;
    }

    public void markPermanentlyFailed(String error) {
        if (status == AdminInvitationDeliveryStatus.CANCELLED) {
            return;
        }

        this.status = AdminInvitationDeliveryStatus.FAILED;
        this.claimedAt = null;
        this.encryptedToken = null;
        this.lastError = truncate(error);
    }

    public void recoverStaleClaim() {
        if (this.status == AdminInvitationDeliveryStatus.PROCESSING) {
            this.status = AdminInvitationDeliveryStatus.PENDING;
            this.claimedAt = null;
        }
    }

    private String truncate(String value) {
        if (value == null || value.isBlank()) {
            return "Unknown email delivery failure.";
        }

        return value.length() <= 4000
                ? value
                : value.substring(0, 4000);
    }

    public UUID getEventId() {
        return eventId;
    }

    public UUID getInvitationId() {
        return invitationId;
    }

    public String getRecipientEmail() {
        return recipientEmail;
    }

    public String getRecipientName() {
        return recipientName;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public String getEncryptedToken() {
        return encryptedToken;
    }

    public AdminInvitationDeliveryStatus getStatus() {
        return status;
    }

    public int getAttemptCount() {
        return attemptCount;
    }

    public Instant getNextAttemptAt() {
        return nextAttemptAt;
    }

    public Instant getClaimedAt() {
        return claimedAt;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public String getLastError() {
        return lastError;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}