package com.pm.notificationservice.application.service.impl;

import com.pm.contracts.auth.UserEmailVerificationRequestedEvent;
import com.pm.notificationservice.application.service.UserEmailVerificationDeliveryService;
import com.pm.notificationservice.domain.model.UserEmailVerificationDelivery;
import com.pm.notificationservice.domain.repository.UserEmailVerificationDeliveryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;

@Service
public class UserEmailVerificationDeliveryServiceImpl
        implements UserEmailVerificationDeliveryService {

    private final UserEmailVerificationDeliveryRepository repository;

    public UserEmailVerificationDeliveryServiceImpl(
            UserEmailVerificationDeliveryRepository repository
    ) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public void registerDelivery(UserEmailVerificationRequestedEvent event) {

        validate(event);

        if (repository.existsById(event.eventId())) {
            return;
        }

        if (!event.expiresAt().isAfter(Instant.now())) {
            return;
        }

        repository.save(
                UserEmailVerificationDelivery.create(
                        event.eventId(),
                        event.userId(),
                        event.recipientEmail().trim(),
                        event.recipientName().trim(),
                        event.expiresAt(),
                        event.encryptedToken()
                )
        );
    }

    private void validate(UserEmailVerificationRequestedEvent event) {

        if (event == null) {
            throw new IllegalArgumentException(
                    "User email verification event is required."
            );
        }

        if (event.eventId() == null
                || event.userId() == null
                || event.expiresAt() == null) {
            throw new IllegalArgumentException(
                    "Verification event ID, user ID and expiry are required."
            );
        }

        if (!StringUtils.hasText(event.recipientEmail())
                || !StringUtils.hasText(event.recipientName())
                || !StringUtils.hasText(event.encryptedToken())) {
            throw new IllegalArgumentException(
                    "Verification event recipient and encrypted token are required."
            );
        }
    }
}