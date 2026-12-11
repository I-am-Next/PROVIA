package com.pm.authservice.infrastructure.outbox;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface OutboxEventRepository
        extends JpaRepository<OutboxEvent, UUID> {

    @Query(
            value = """
            SELECT *
            FROM outbox_events
            WHERE
                (
                    status = 'PENDING'
                    AND next_attempt_at <= :now
                )
                OR
                (
                    status = 'PROCESSING'
                    AND claimed_at <= :leaseCutoff
                )
            ORDER BY created_at ASC
            LIMIT :#{#pageable.pageSize}
            FOR UPDATE SKIP LOCKED
            """,
            nativeQuery = true
    )
    List<OutboxEvent> claimBatch(
            @Param("now") Instant now,
            @Param("leaseCutoff") Instant leaseCutoff,
            Pageable pageable
    );
}