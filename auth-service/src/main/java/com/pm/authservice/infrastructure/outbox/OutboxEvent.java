package com.pm.authservice.infrastructure.outbox;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "outbox_events")
public class OutboxEvent {

    public enum Status {
        PENDING,
        PROCESSING,
        PUBLISHED,
        DEAD
    }

    private static final int MAX_ATTEMPTS = 10;

    @Id
    private UUID id;

    @Column(nullable = false, unique = true)
    private UUID eventId;

    @Column(nullable = false)
    private UUID aggregateId;

    @Column(nullable = false, length = 100)
    private String aggregateType;

    @Column(nullable = false, length = 150)
    private String eventType;

    @Column(nullable = false)
    private int eventVersion;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String payload;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Status status;

    @Column(nullable = false)
    private int attempts;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant nextAttemptAt;

    private Instant claimedAt;

    private Instant publishedAt;

    @Column(columnDefinition = "TEXT")
    private String lastError;

    protected OutboxEvent() {
    }

    private OutboxEvent(
            UUID id,
            UUID eventId,
            UUID aggregateId,
            String aggregateType,
            String eventType,
            int eventVersion,
            String payload,
            Instant now
    ) {
        this.id = id;
        this.eventId = eventId;
        this.aggregateId = aggregateId;
        this.aggregateType = aggregateType;
        this.eventType = eventType;
        this.eventVersion = eventVersion;
        this.payload = payload;
        this.status = Status.PENDING;
        this.attempts = 0;
        this.createdAt = now;
        this.nextAttemptAt = now;
    }

    public static OutboxEvent create(
            UUID eventId,
            UUID aggregateId,
            String aggregateType,
            String eventType,
            int eventVersion,
            String payload
    ) {
        Instant now = Instant.now();

        return new OutboxEvent(
                UUID.randomUUID(),
                eventId,
                aggregateId,
                aggregateType,
                eventType,
                eventVersion,
                payload,
                now
        );
    }

    public void claim() {
        if (status != Status.PENDING &&
                status != Status.PROCESSING) {
            throw new IllegalStateException(
                    "Only pending or expired processing events can be claimed"
            );
        }

        status = Status.PROCESSING;
        attempts++;
        claimedAt = Instant.now();
        lastError = null;
    }

    public void markPublished() {
        if (status != Status.PROCESSING) {
            throw new IllegalStateException(
                    "Only processing events can be published"
            );
        }

        status = Status.PUBLISHED;
        publishedAt = Instant.now();
        claimedAt = null;
        lastError = null;
    }

    public void scheduleRetry(String error, Instant retryAt) {
        if (status != Status.PROCESSING) {
            throw new IllegalStateException(
                    "Only processing events can be retried"
            );
        }

        lastError = truncate(error);
        claimedAt = null;

        if (attempts >= MAX_ATTEMPTS) {
            status = Status.DEAD;
            return;
        }

        status = Status.PENDING;
        nextAttemptAt = retryAt;
    }

    private String truncate(String value) {
        if (value == null) {
            return "Unknown publication error";
        }

        return value.length() > 4000
                ? value.substring(0, 4000)
                : value;
    }

    public UUID getId() {
        return id;
    }

    public UUID getEventId() {
        return eventId;
    }

    public UUID getAggregateId() {
        return aggregateId;
    }

    public String getAggregateType() {
        return aggregateType;
    }

    public String getEventType() {
        return eventType;
    }

    public int getEventVersion() {
        return eventVersion;
    }

    public String getPayload() {
        return payload;
    }

    public Status getStatus() {
        return status;
    }

    public int getAttempts() {
        return attempts;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getNextAttemptAt() {
        return nextAttemptAt;
    }

    public Instant getClaimedAt() {
        return claimedAt;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }

    public String getLastError() {
        return lastError;
    }
}
