package com.pm.searchservice.infrastructure.idempotency;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Service
public class EventInboxService {

    private static final Logger log =
            LoggerFactory.getLogger(EventInboxService.class);

    private final InboxEventRepository repository;

    private final int processingTimeoutSeconds;
    private final int maxAttempts;
    private final long initialBackoffMillis;
    private final long maxBackoffMillis;

    public EventInboxService(
            InboxEventRepository repository,

            @Value("${search.inbox.processing-timeout:120}")
            int processingTimeoutSeconds,

            @Value("${search.inbox.max-attempts:10}")
            int maxAttempts,

            @Value("${search.inbox.initial-backoff:5000}")
            long initialBackoffMillis,

            @Value("${search.inbox.max-backoff:300000}")
            long maxBackoffMillis
    ) {
        this.repository = repository;
        this.processingTimeoutSeconds = processingTimeoutSeconds;
        this.maxAttempts = maxAttempts;
        this.initialBackoffMillis = initialBackoffMillis;
        this.maxBackoffMillis = maxBackoffMillis;

        if (processingTimeoutSeconds <= 0
                || maxAttempts <= 0
                || initialBackoffMillis <= 0
                || maxBackoffMillis < initialBackoffMillis) {

            throw new IllegalArgumentException(
                    "Invalid Search inbox retry configuration"
            );
        }
    }

    @Transactional
    public Optional<UUID> accept(
            UUID eventId,
            String topic,
            String eventType,
            int eventVersion,
            UUID aggregateId,
            String payload
    ) {

        int inserted = repository.insertIfAbsent(
                eventId,
                topic,
                eventType,
                eventVersion,
                aggregateId,
                payload
        );

        if (inserted == 1) {
            log.info(
                    "Event registered in inbox. topic={}, eventType={}, " +
                            "eventId={}, aggregateId={}",
                    topic,
                    eventType,
                    eventId,
                    aggregateId
            );
        } else {
            log.debug(
                    "Event already exists in inbox. topic={}, eventType={}, " +
                            "eventId={}, aggregateId={}",
                    topic,
                    eventType,
                    eventId,
                    aggregateId
            );
        }

        UUID processingToken = UUID.randomUUID();

        int claimed = repository.claim(
                eventId,
                processingToken,
                maxAttempts
        );

        if (claimed != 1) {
            log.info(
                    "Inbox event not eligible for processing. " +
                            "topic={}, eventType={}, eventId={}",
                    topic,
                    eventType,
                    eventId
            );

            return Optional.empty();
        }

        log.info(
                "Inbox event claimed. eventId={}, attemptLimit={}",
                eventId,
                maxAttempts
        );

        return Optional.of(processingToken);
    }

    @Transactional
    public void markProcessed(
            UUID eventId,
            UUID processingToken
    ) {

        int updated = repository.markProcessed(
                eventId,
                processingToken
        );

        if (updated != 1) {
            throw new IllegalStateException(
                    "Unable to mark inbox event as processed: "
                            + eventId
            );
        }

        log.info(
                "Inbox event marked PROCESSED. eventId={}",
                eventId
        );
    }

    @Transactional
    public void markFailed(
            UUID eventId,
            UUID processingToken,
            String errorMessage
    ) {

        String safeError = sanitizeError(errorMessage);

        int updated = repository.markFailed(
                eventId,
                processingToken,
                safeError,
                maxAttempts,
                initialBackoffMillis,
                maxBackoffMillis
        );

        if (updated != 1) {
            log.error(
                    "Failed to record inbox processing failure. " +
                            "eventId={}",
                    eventId
            );

            throw new IllegalStateException(
                    "Unable to record inbox failure: " + eventId
            );
        }

        log.warn(
                "Inbox failure recorded. eventId={}, maxAttempts={}, error={}",
                eventId,
                maxAttempts,
                safeError
        );
    }

    /*
     * Retained for compatibility with existing callers.
     * New processing code should use markFailed().
     */
    @Transactional
    @Deprecated
    public void markPending(
            UUID eventId,
            UUID processingToken
    ) {
        markFailed(
                eventId,
                processingToken,
                "Processing failed without a recorded exception message"
        );
    }

    @Transactional
    public void requeueStaleProcessing() {

        int recovered = repository.requeueStaleProcessing(
                processingTimeoutSeconds,
                maxAttempts,
                initialBackoffMillis,
                maxBackoffMillis
        );

        if (recovered > 0) {
            log.warn(
                    "Recovered stale inbox events. count={}, " +
                            "processingTimeoutSeconds={}",
                    recovered,
                    processingTimeoutSeconds
            );
        }
    }

    @Transactional
    public Optional<UUID> claimForReplay(
            UUID eventId
    ) {

        UUID processingToken = UUID.randomUUID();

        int claimed = repository.claim(
                eventId,
                processingToken,
                maxAttempts
        );

        if (claimed != 1) {
            return Optional.empty();
        }

        log.info(
                "Inbox event claimed for replay. eventId={}",
                eventId
        );

        return Optional.of(processingToken);
    }

    private String sanitizeError(String errorMessage) {

        if (errorMessage == null || errorMessage.isBlank()) {
            return "Unknown processing failure";
        }

        String error = errorMessage.trim();

        if (error.length() > 2000) {
            return error.substring(0, 2000);
        }

        return error;
    }
}