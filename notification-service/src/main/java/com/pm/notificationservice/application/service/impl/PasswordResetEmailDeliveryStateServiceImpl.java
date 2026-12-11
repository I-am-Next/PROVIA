package com.pm.notificationservice.application.service.impl;

import com.pm.notificationservice.application.service.PasswordResetEmailDeliveryStateService;
import com.pm.notificationservice.config.PasswordResetEmailProperties;
import com.pm.notificationservice.domain.model.PasswordResetEmailDelivery;
import com.pm.notificationservice.domain.repository.PasswordResetEmailDeliveryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class PasswordResetEmailDeliveryStateServiceImpl
        implements PasswordResetEmailDeliveryStateService {

    private final PasswordResetEmailDeliveryRepository repository;
    private final PasswordResetEmailProperties properties;

    public PasswordResetEmailDeliveryStateServiceImpl(
            PasswordResetEmailDeliveryRepository repository,
            PasswordResetEmailProperties properties
    ) {
        this.repository = repository;
        this.properties = properties;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markAcceptedByProvider(UUID eventId) {
        findDelivery(eventId).markAcceptedByProvider(Instant.now());
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(UUID eventId, Exception exception) {
        PasswordResetEmailDelivery delivery = findDelivery(eventId);

        long initialDelay =
                properties.delivery().initialRetryDelaySeconds();

        // First retry waits for the configured initial delay.
        // Later retries use exponential backoff.
        int retryNumber = Math.max(0, delivery.getAttemptCount() - 1);

        long multiplier = 1L << Math.min(retryNumber, 10);

        long delaySeconds = Math.min(
                initialDelay * multiplier,
                3600
        );

        delivery.scheduleRetry(
                exception == null ? null : exception.getMessage(),
                Instant.now().plusSeconds(delaySeconds),
                properties.delivery().maxAttempts()
        );
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markPermanentlyFailed(
            UUID eventId,
            Exception exception
    ) {
        findDelivery(eventId).markPermanentlyFailed(
                exception == null ? null : exception.getMessage()
        );
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markExpired(UUID eventId) {
        findDelivery(eventId).markExpired();
    }

    private PasswordResetEmailDelivery findDelivery(UUID eventId) {
        return repository.findById(eventId)
                .orElseThrow(() -> new IllegalStateException(
                        "Password reset email delivery not found: " + eventId
                ));
    }
}
