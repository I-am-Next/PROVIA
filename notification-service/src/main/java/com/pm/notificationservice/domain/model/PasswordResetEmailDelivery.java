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
        name = "password_reset_email_deliveries",
        indexes = {
                @Index(
                        name = "idx_password_reset_delivery_status",
                        columnList = "status, next_attempt_at"
                ),
                @Index(
                        name = "idx_password_reset_delivery_claimed",
                        columnList = "status, claimed_at"
                )
        }
)
public class PasswordResetEmailDelivery {

    @Id
    @Column(name = "event_id", nullable = false, updatable = false)
    private UUID eventId;

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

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
    private PasswordResetEmailDeliveryStatus status;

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

    protected PasswordResetEmailDelivery() {
    }

    private PasswordResetEmailDelivery(
            UUID eventId,
            UUID userId,
            String recipientEmail,
            String recipientName,
            Instant expiresAt,
            String encryptedToken,
            Instant now
    ) {
        this.eventId = eventId;
        this.userId = userId;
        this.recipientEmail = recipientEmail;
        this.recipientName = recipientName;
        this.expiresAt = expiresAt;
        this.encryptedToken = encryptedToken;
        this.status = PasswordResetEmailDeliveryStatus.PENDING;
        this.attemptCount = 0;
        this.nextAttemptAt = now;
        this.createdAt = now;
    }

    public static PasswordResetEmailDelivery create(
            UUID eventId,
            UUID userId,
            String recipientEmail,
            String recipientName,
            Instant expiresAt,
            String encryptedToken
    ) {
        if (eventId == null
                || userId == null
                || recipientEmail == null
                || recipientEmail.isBlank()
                || recipientName == null
                || recipientName.isBlank()
                || expiresAt == null
                || encryptedToken == null
                || encryptedToken.isBlank()) {
            throw new IllegalArgumentException(
                    "Password reset email delivery fields are required."
            );
        }

        return new PasswordResetEmailDelivery(
                eventId,
                userId,
                recipientEmail.trim(),
                recipientName.trim(),
                expiresAt,
                encryptedToken,
                Instant.now()
        );
    }

    public void markProcessing(Instant now) {
        if (status != PasswordResetEmailDeliveryStatus.PENDING) {
            throw new IllegalStateException(
                    "Only pending password-reset deliveries can be claimed."
            );
        }

        if (now == null) {
            throw new IllegalArgumentException(
                    "Claim timestamp is required."
            );
        }

        status = PasswordResetEmailDeliveryStatus.PROCESSING;
        claimedAt = now;

        // Count each actual delivery attempt, including attempts
        // interrupted by an application crash.
        attemptCount++;
    }

    public void markAcceptedByProvider(Instant now) {
        requireProcessing();

        status = PasswordResetEmailDeliveryStatus.ACCEPTED_BY_PROVIDER;
        submittedAt = now;
        claimedAt = null;
        encryptedToken = null;
        lastError = null;
    }

    public void markExpired() {
        requireProcessing();

        status = PasswordResetEmailDeliveryStatus.EXPIRED;
        claimedAt = null;
        encryptedToken = null;
        lastError = "Password reset token expired before email submission.";
    }

    public void scheduleRetry(
            String error,
            Instant nextAttempt,
            int maxAttempts
    ) {
        requireProcessing();

        if (nextAttempt == null || maxAttempts < 1) {
            throw new IllegalArgumentException(
                    "Retry timestamp and maximum attempts are required."
            );
        }

        lastError = truncate(error);
        claimedAt = null;

        if (attemptCount >= maxAttempts) {
            markPermanentlyFailed(error);
            return;
        }

        status = PasswordResetEmailDeliveryStatus.PENDING;
        nextAttemptAt = nextAttempt;
    }

    public void markPermanentlyFailed(String error) {
        status = PasswordResetEmailDeliveryStatus.FAILED;
        claimedAt = null;
        encryptedToken = null;
        lastError = truncate(error);
    }

    public void recoverStaleClaim(
            Instant now,
            int maxAttempts
    ) {
        if (status != PasswordResetEmailDeliveryStatus.PROCESSING) {
            return;
        }

        claimedAt = null;

        if (attemptCount >= maxAttempts) {
            markPermanentlyFailed(
                    "Maximum delivery attempts reached after interrupted processing."
            );
            return;
        }

        status = PasswordResetEmailDeliveryStatus.PENDING;
        nextAttemptAt = now;
        lastError = "Previous delivery attempt was interrupted.";
    }

    private void requireProcessing() {
        if (status != PasswordResetEmailDeliveryStatus.PROCESSING) {
            throw new IllegalStateException(
                    "Password-reset delivery must be PROCESSING for this operation."
            );
        }
    }

    private String truncate(String value) {
        if (value == null || value.isBlank()) {
            return "Unknown password-reset email delivery failure.";
        }

        return value.length() <= 4000
                ? value
                : value.substring(0, 4000);
    }

    public UUID getEventId() {
        return eventId;
    }

    public UUID getUserId() {
        return userId;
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

    public PasswordResetEmailDeliveryStatus getStatus() {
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
