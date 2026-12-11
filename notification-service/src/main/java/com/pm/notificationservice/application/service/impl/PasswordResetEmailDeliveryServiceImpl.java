package com.pm.notificationservice.application.service.impl;

import com.pm.contracts.auth.UserPasswordResetRequestedEvent;
import com.pm.notificationservice.application.service.PasswordResetEmailDeliveryService;
import com.pm.notificationservice.domain.model.PasswordResetEmailDelivery;
import com.pm.notificationservice.domain.repository.PasswordResetEmailDeliveryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;

@Service
public class PasswordResetEmailDeliveryServiceImpl
        implements PasswordResetEmailDeliveryService {

    private final PasswordResetEmailDeliveryRepository repository;

    public PasswordResetEmailDeliveryServiceImpl(
            PasswordResetEmailDeliveryRepository repository
    ) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public void registerDelivery(UserPasswordResetRequestedEvent event) {
        validate(event);

        // Kafka may redeliver an event. The event ID is the idempotency key.
        if (repository.existsById(event.eventId())) {
            return;
        }

        // Do not queue an email whose reset token has already expired.
        if (!event.expiresAt().isAfter(Instant.now())) {
            return;
        }

        repository.save(
                PasswordResetEmailDelivery.create(
                        event.eventId(),
                        event.userId(),
                        event.recipientEmail().trim(),
                        event.recipientName().trim(),
                        event.expiresAt(),
                        event.encryptedToken()
                )
        );
    }

    private void validate(UserPasswordResetRequestedEvent event) {
        if (event == null) {
            throw new IllegalArgumentException(
                    "Password reset event is required."
            );
        }

        if (event.eventId() == null
                || event.userId() == null
                || event.expiresAt() == null) {
            throw new IllegalArgumentException(
                    "Password reset event ID, user ID and expiry are required."
            );
        }

        if (!StringUtils.hasText(event.recipientEmail())
                || !StringUtils.hasText(event.recipientName())
                || !StringUtils.hasText(event.encryptedToken())) {
            throw new IllegalArgumentException(
                    "Password reset recipient and encrypted token are required."
            );
        }
    }
}
