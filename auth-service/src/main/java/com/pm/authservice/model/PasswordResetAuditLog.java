package com.pm.authservice.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "password_reset_audit_logs")
public class PasswordResetAuditLog {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @Column(name = "user_id")
    private UUID userId;

    @Column(name = "email_hash", length = 64)
    private String emailHash;

    @Column(nullable = false, length = 48)
    private String action;

    @Column(nullable = false, length = 32)
    private String outcome;

    @Column(name = "source_ip", length = 64)
    private String sourceIp;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected PasswordResetAuditLog() {
    }

    private PasswordResetAuditLog(
            UUID userId,
            String emailHash,
            String action,
            String outcome,
            String sourceIp
    ) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.emailHash = emailHash;
        this.action = requireText(action, "Audit action is required.");
        this.outcome = requireText(outcome, "Audit outcome is required.");
        this.sourceIp = normalizeIp(sourceIp);
        this.occurredAt = Instant.now();
    }

    public static PasswordResetAuditLog create(
            UUID userId,
            String emailHash,
            String action,
            String outcome,
            String sourceIp
    ) {
        return new PasswordResetAuditLog(
                userId,
                emailHash,
                action,
                outcome,
                sourceIp
        );
    }

    private static String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }

    private static String normalizeIp(String sourceIp) {
        if (sourceIp == null || sourceIp.isBlank()) {
            return null;
        }

        return sourceIp.length() <= 64
                ? sourceIp.trim()
                : sourceIp.substring(0, 64);
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getEmailHash() {
        return emailHash;
    }

    public String getAction() {
        return action;
    }

    public String getOutcome() {
        return outcome;
    }

    public String getSourceIp() {
        return sourceIp;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }
}
