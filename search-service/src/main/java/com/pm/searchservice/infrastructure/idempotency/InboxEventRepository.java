package com.pm.searchservice.infrastructure.idempotency;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface InboxEventRepository
        extends JpaRepository<InboxEvent, UUID> {

    /**
     * Insert an event only if it does not already exist.
     */
    @Modifying
    @Query(
            value = """
                    INSERT INTO search_inbox_events (
                        event_id,
                        topic,
                        event_type,
                        event_version,
                        aggregate_id,
                        payload,
                        status,
                        received_at
                    )
                    VALUES (
                        :eventId,
                        :topic,
                        :eventType,
                        :eventVersion,
                        :aggregateId,
                        :payload,
                        'PENDING',
                        CURRENT_TIMESTAMP
                    )
                    ON CONFLICT (event_id) DO NOTHING
                    """,
            nativeQuery = true
    )
    int insertIfAbsent(
            @Param("eventId") UUID eventId,
            @Param("topic") String topic,
            @Param("eventType") String eventType,
            @Param("eventVersion") int eventVersion,
            @Param("aggregateId") UUID aggregateId,
            @Param("payload") String payload
    );

    /**
     * Atomically claim an eligible event.
     *
     * Every successful claim consumes one attempt.
     */
    @Modifying
    @Query(
            value = """
                    UPDATE search_inbox_events
                    SET
                        status = 'PROCESSING',
                        processing_started_at = CURRENT_TIMESTAMP,
                        processing_token = :processingToken,
                        attempt_count = attempt_count + 1
                    WHERE event_id = :eventId
                      AND status = 'PENDING'
                      AND attempt_count < :maxAttempts
                      AND next_attempt_at <= CURRENT_TIMESTAMP
                    """,
            nativeQuery = true
    )
    int claim(
            @Param("eventId") UUID eventId,
            @Param("processingToken") UUID processingToken,
            @Param("maxAttempts") int maxAttempts
    );

    /**
     * Mark an event as successfully processed.
     */
    @Modifying
    @Query(
            value = """
                    UPDATE search_inbox_events
                    SET
                        status = 'PROCESSED',
                        processed_at = CURRENT_TIMESTAMP,
                        processing_started_at = NULL,
                        processing_token = NULL
                    WHERE event_id = :eventId
                      AND status = 'PROCESSING'
                      AND processing_token = :processingToken
                    """,
            nativeQuery = true
    )
    int markProcessed(
            @Param("eventId") UUID eventId,
            @Param("processingToken") UUID processingToken
    );

    /**
     * Record a processing failure.
     *
     * Events reaching the attempt limit become DEAD_LETTER.
     * Terminal events retain their existing next_attempt_at
     * to respect the database NOT NULL constraint.
     */
    @Modifying
    @Query(
            value = """
                    UPDATE search_inbox_events
                    SET
                        status = CASE
                            WHEN attempt_count >= :maxAttempts
                                THEN 'DEAD_LETTER'
                            ELSE 'PENDING'
                        END,

                        last_error = :errorMessage,

                        last_failed_at = CURRENT_TIMESTAMP,

                        next_attempt_at = CASE
                            WHEN attempt_count >= :maxAttempts
                                THEN next_attempt_at
                            ELSE CURRENT_TIMESTAMP +
                                (
                                    LEAST(
                                        CAST(:maxBackoffMillis AS DOUBLE PRECISION),
                                        CAST(:initialBackoffMillis AS DOUBLE PRECISION)
                                        * POWER(
                                            2,
                                            GREATEST(attempt_count - 1, 0)
                                        )
                                    )
                                    * INTERVAL '1 millisecond'
                                )
                        END,

                        processing_started_at = NULL,
                        processing_token = NULL

                    WHERE event_id = :eventId
                      AND status = 'PROCESSING'
                      AND processing_token = :processingToken
                    """,
            nativeQuery = true
    )
    int markFailed(
            @Param("eventId") UUID eventId,
            @Param("processingToken") UUID processingToken,
            @Param("errorMessage") String errorMessage,
            @Param("maxAttempts") int maxAttempts,
            @Param("initialBackoffMillis") long initialBackoffMillis,
            @Param("maxBackoffMillis") long maxBackoffMillis
    );

    /**
     * Recover events abandoned by crashed or timed-out workers.
     *
     * The attempt was already counted when the event was claimed.
     * Do not increment it again during recovery.
     */
    @Modifying
    @Query(
            value = """
                    UPDATE search_inbox_events
                    SET
                        status = CASE
                            WHEN attempt_count >= :maxAttempts
                                THEN 'DEAD_LETTER'
                            ELSE 'PENDING'
                        END,

                        last_error =
                            'Processing lease expired before completion',

                        last_failed_at = CURRENT_TIMESTAMP,

                        next_attempt_at = CASE
                            WHEN attempt_count >= :maxAttempts
                                THEN next_attempt_at
                            ELSE CURRENT_TIMESTAMP +
                                (
                                    LEAST(
                                        CAST(:maxBackoffMillis AS DOUBLE PRECISION),
                                        CAST(:initialBackoffMillis AS DOUBLE PRECISION)
                                        * POWER(
                                            2,
                                            GREATEST(attempt_count - 1, 0)
                                        )
                                    )
                                    * INTERVAL '1 millisecond'
                                )
                        END,

                        processing_started_at = NULL,
                        processing_token = NULL

                    WHERE status = 'PROCESSING'
                      AND processing_started_at <
                          CURRENT_TIMESTAMP -
                          (
                              CAST(:staleSeconds AS INTEGER)
                              * INTERVAL '1 second'
                          )
                    """,
            nativeQuery = true
    )
    int requeueStaleProcessing(
            @Param("staleSeconds") int staleSeconds,
            @Param("maxAttempts") int maxAttempts,
            @Param("initialBackoffMillis") long initialBackoffMillis,
            @Param("maxBackoffMillis") long maxBackoffMillis
    );

    /**
     * Retrieve events eligible for automatic replay.
     */
    @Query(
            value = """
                    SELECT *
                    FROM search_inbox_events
                    WHERE status = 'PENDING'
                      AND next_attempt_at <= CURRENT_TIMESTAMP
                    ORDER BY received_at ASC
                    LIMIT 100
                    """,
            nativeQuery = true
    )
    List<InboxEvent> findReadyForReplay();
}
