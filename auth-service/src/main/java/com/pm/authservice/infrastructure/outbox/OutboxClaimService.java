package com.pm.authservice.infrastructure.outbox;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class OutboxClaimService {

    private static final int BATCH_SIZE = 100;
    private static final long LEASE_SECONDS = 120;

    private final OutboxEventRepository repository;

    public OutboxClaimService(OutboxEventRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public List<ClaimedOutboxEvent> claimPendingEvents() {

        Instant now = Instant.now();
        Instant leaseCutoff = now.minusSeconds(LEASE_SECONDS);

        List<OutboxEvent> events = repository.claimBatch(
                now,
                leaseCutoff,
                PageRequest.of(0, BATCH_SIZE)
        );

        return events.stream()
                .map(event -> {
                    event.claim();

                    return new ClaimedOutboxEvent(
                            event.getId(),
                            event.getEventId(),
                            event.getAggregateId(),
                            event.getEventType(),
                            event.getPayload(),
                            event.getAttempts()
                    );
                })
                .toList();
    }

    public record ClaimedOutboxEvent(
            UUID outboxId,
            UUID eventId,
            UUID aggregateId,
            String eventType,
            String payload,
            int attempts
    ) {
    }
}
