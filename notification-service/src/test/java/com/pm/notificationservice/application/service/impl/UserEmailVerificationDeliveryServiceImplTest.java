package com.pm.notificationservice.application.service.impl;

import com.pm.contracts.auth.UserEmailVerificationRequestedEvent;
import com.pm.notificationservice.domain.repository.UserEmailVerificationDeliveryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserEmailVerificationDeliveryServiceImplTest {

    @Mock
    private UserEmailVerificationDeliveryRepository repository;

    private UserEmailVerificationDeliveryServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new UserEmailVerificationDeliveryServiceImpl(repository);
    }

    @Test
    void shouldPersistNewVerificationDelivery() {

        UserEmailVerificationRequestedEvent event = validEvent();

        when(repository.existsById(event.eventId())).thenReturn(false);

        service.registerDelivery(event);

        verify(repository).save(argThat(delivery ->
                delivery.getEventId().equals(event.eventId())
                        && delivery.getUserId().equals(event.userId())
                        && delivery.getRecipientEmail().equals(event.recipientEmail())
                        && delivery.getStatus().name().equals("PENDING")
        ));
    }

    @Test
    void shouldIgnoreDuplicateEvent() {

        UserEmailVerificationRequestedEvent event = validEvent();

        when(repository.existsById(event.eventId())).thenReturn(true);

        service.registerDelivery(event);

        verify(repository, never()).save(any());
    }

    @Test
    void shouldIgnoreExpiredEvent() {

        UserEmailVerificationRequestedEvent event = new UserEmailVerificationRequestedEvent(
                UUID.randomUUID(),
                1,
                Instant.now(),
                UUID.randomUUID(),
                "user@example.com",
                "Test User",
                Instant.now().minusSeconds(60),
                "v1:encrypted-token"
        );

        when(repository.existsById(event.eventId())).thenReturn(false);

        service.registerDelivery(event);

        verify(repository, never()).save(any());
    }

    @Test
    void shouldRejectNullEvent() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.registerDelivery(null)
        );

        verifyNoInteractions(repository);
    }

    private UserEmailVerificationRequestedEvent validEvent() {
        return new UserEmailVerificationRequestedEvent(
                UUID.randomUUID(),
                1,
                Instant.now(),
                UUID.randomUUID(),
                "user@example.com",
                "Test User",
                Instant.now().plusSeconds(3600),
                "v1:encrypted-token"
        );
    }
}