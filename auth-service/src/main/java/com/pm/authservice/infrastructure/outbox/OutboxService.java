
package com.pm.authservice.infrastructure.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pm.authservice.model.User;
import com.pm.contracts.auth.UserEmailVerificationRequestedEvent;
import com.pm.contracts.auth.UserPasswordResetRequestedEvent;
import com.pm.contracts.auth.UserRegisteredEvent;
import com.pm.contracts.common.DomainEvent;
import com.pm.contracts.common.EventEnvelope;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class OutboxService {

    private final OutboxEventRepository repository;
    private final ObjectMapper objectMapper;

    public OutboxService(
            OutboxEventRepository repository,
            ObjectMapper objectMapper
    ) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void recordUserRegistered(User user) {
        UserRegisteredEvent event = new UserRegisteredEvent(
                UUID.randomUUID(),
                1,
                Instant.now(),
                user.getId().toString(),
                user.getEmail(),
                "USER"
        );

        record(event);
    }

    @Transactional
    public void recordEmailVerificationRequested(
            User user,
            String encryptedToken,
            Instant expiresAt
    ) {
        UserEmailVerificationRequestedEvent event =
                new UserEmailVerificationRequestedEvent(
                        UUID.randomUUID(),
                        1,
                        Instant.now(),
                        user.getId(),
                        user.getEmail(),
                        user.getFullName(),
                        expiresAt,
                        encryptedToken
                );

        record(event);
    }

    @Transactional
    public void recordPasswordResetRequested(
            User user,
            String encryptedToken,
            Instant expiresAt
    ) {
        UserPasswordResetRequestedEvent event =
                new UserPasswordResetRequestedEvent(
                        UUID.randomUUID(),
                        1,
                        Instant.now(),
                        user.getId(),
                        user.getEmail(),
                        user.getFullName(),
                        expiresAt,
                        encryptedToken
                );

        record(event);
    }

    private void record(DomainEvent event) {
        EventEnvelope<DomainEvent> envelope =
                new EventEnvelope<>(
                        event.eventType(),
                        event.eventVersion(),
                        event
                );

        try {
            String payload = objectMapper.writeValueAsString(envelope);

            repository.save(
                    OutboxEvent.create(
                            event.eventId(),
                            event.aggregateId(),
                            event.aggregateType(),
                            event.eventType(),
                            event.eventVersion(),
                            payload
                    )
            );

        } catch (JsonProcessingException exception) {
            throw new IllegalStateException(
                    "Could not serialize domain event: " + event.eventType(),
                    exception
            );
        }
    }

    @Transactional
    public void markPublished(UUID outboxId) {
        OutboxEvent event = repository.findById(outboxId)
                .orElseThrow(() -> new IllegalStateException(
                        "Outbox event not found: " + outboxId
                ));

        event.markPublished();
    }

    @Transactional
    public void scheduleRetry(UUID outboxId, String error) {
        OutboxEvent event = repository.findById(outboxId)
                .orElseThrow(() -> new IllegalStateException(
                        "Outbox event not found: " + outboxId
                ));

        long delaySeconds = Math.min(
                3600,
                5L * (1L << Math.min(event.getAttempts() - 1, 10))
        );

        event.scheduleRetry(
                error,
                Instant.now().plusSeconds(delaySeconds)
        );
    }
}
