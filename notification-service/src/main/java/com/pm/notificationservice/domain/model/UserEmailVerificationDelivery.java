package com.pm.notificationservice.domain.model;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "user_email_verification_deliveries",
        indexes = {
                @Index(
                        name = "idx_user_verification_delivery_status",
                        columnList = "status, next_attempt_at"
                ),
                @Index(
                        name = "idx_user_verification_delivery_claimed",
                        columnList = "status, claimed_at"
                )
        }
)
public class UserEmailVerificationDelivery {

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
    private UserEmailVerificationDeliveryStatus status;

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

    protected UserEmailVerificationDelivery() {
    }

    private UserEmailVerificationDelivery(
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
        this.status = UserEmailVerificationDeliveryStatus.PENDING;
        this.attemptCount = 0;
        this.nextAttemptAt = now;
        this.createdAt = now;
    }

    public static UserEmailVerificationDelivery create(
            UUID eventId,
            UUID userId,
            String recipientEmail,
            String recipientName,
            Instant expiresAt,
            String encryptedToken
    ) {
        return new UserEmailVerificationDelivery(
                eventId,
                userId,
                recipientEmail,
                recipientName,
                expiresAt,
                encryptedToken,
                Instant.now()
        );
    }

    public void markProcessing(Instant now) {
        if (status != UserEmailVerificationDeliveryStatus.PENDING) {
            throw new IllegalStateException(
                    "Only pending verification deliveries can be claimed."
            );
        }

        status = UserEmailVerificationDeliveryStatus.PROCESSING;
        claimedAt = now;
    }

    public void markAcceptedByProvider(Instant now) {
        status = UserEmailVerificationDeliveryStatus.ACCEPTED_BY_PROVIDER;
        submittedAt = now;
        claimedAt = null;
        encryptedToken = null;
        lastError = null;
    }

    public void markExpired() {
        status = UserEmailVerificationDeliveryStatus.EXPIRED;
        claimedAt = null;
        encryptedToken = null;
        lastError = "Verification token expired before email submission.";
    }

    public void scheduleRetry(
            String error,
            Instant nextAttempt,
            int maxAttempts
    ) {
        attemptCount++;
        lastError = truncate(error);
        claimedAt = null;

        if (attemptCount >= maxAttempts) {
            markPermanentlyFailed(error);
            return;
        }

        status = UserEmailVerificationDeliveryStatus.PENDING;
        nextAttemptAt = nextAttempt;
    }

    public void markPermanentlyFailed(String error) {
        status = UserEmailVerificationDeliveryStatus.FAILED;
        claimedAt = null;
        encryptedToken = null;
        lastError = truncate(error);
    }

    public void recoverStaleClaim() {
        if (status == UserEmailVerificationDeliveryStatus.PROCESSING) {
            status = UserEmailVerificationDeliveryStatus.PENDING;
            claimedAt = null;
        }
    }

    private String truncate(String value) {
        if (value == null || value.isBlank()) {
            return "Unknown verification email delivery failure.";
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

    public UserEmailVerificationDeliveryStatus getStatus() {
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