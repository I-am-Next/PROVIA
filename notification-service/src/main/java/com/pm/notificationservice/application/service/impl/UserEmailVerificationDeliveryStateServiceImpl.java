package com.pm.notificationservice.application.service.impl;

import com.pm.notificationservice.application.service.UserEmailVerificationDeliveryStateService;
import com.pm.notificationservice.config.UserEmailVerificationProperties;
import com.pm.notificationservice.domain.model.UserEmailVerificationDelivery;
import com.pm.notificationservice.domain.repository.UserEmailVerificationDeliveryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class UserEmailVerificationDeliveryStateServiceImpl
        implements UserEmailVerificationDeliveryStateService {

    private final UserEmailVerificationDeliveryRepository repository;
    private final UserEmailVerificationProperties properties;

    public UserEmailVerificationDeliveryStateServiceImpl(
            UserEmailVerificationDeliveryRepository repository,
            UserEmailVerificationProperties properties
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

        UserEmailVerificationDelivery delivery = findDelivery(eventId);

        long initialDelay =
                properties.delivery().initialRetryDelaySeconds();

        long multiplier = 1L << Math.min(delivery.getAttemptCount(), 10);

        long delaySeconds = Math.min(initialDelay * multiplier, 3600);

        delivery.scheduleRetry(
                exception == null ? null : exception.getMessage(),
                Instant.now().plusSeconds(delaySeconds),
                properties.delivery().maxAttempts()
        );
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markPermanentlyFailed(UUID eventId, Exception exception) {
        findDelivery(eventId).markPermanentlyFailed(
                exception == null ? null : exception.getMessage()
        );
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markExpired(UUID eventId) {
        findDelivery(eventId).markExpired();
    }

    private UserEmailVerificationDelivery findDelivery(UUID eventId) {
        return repository.findById(eventId)
                .orElseThrow(() -> new IllegalStateException(
                        "Verification email delivery not found: " + eventId
                ));
    }
}
