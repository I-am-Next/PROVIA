package com.pm.notificationservice.application.service.impl;

import com.pm.notificationservice.application.service.AdminInvitationEmailDeliveryStateService;
import com.pm.notificationservice.domain.model.AdminInvitationEmailDelivery;
import com.pm.notificationservice.domain.repository.AdminInvitationEmailDeliveryRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class AdminInvitationEmailDeliveryStateServiceImpl
        implements AdminInvitationEmailDeliveryStateService {

    private final AdminInvitationEmailDeliveryRepository repository;
    private final int maxAttempts;
    private final long initialRetryDelaySeconds;

    public AdminInvitationEmailDeliveryStateServiceImpl(
            AdminInvitationEmailDeliveryRepository repository,
            @Value("${notification.admin-invitation.delivery.max-attempts:8}")
            int maxAttempts,
            @Value("${notification.admin-invitation.delivery.initial-retry-delay-seconds:30}")
            long initialRetryDelaySeconds
    ) {
        this.repository = repository;
        this.maxAttempts = maxAttempts;
        this.initialRetryDelaySeconds = initialRetryDelaySeconds;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markAcceptedByProvider(UUID eventId) {
        findDelivery(eventId).markAcceptedByProvider(Instant.now());
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(UUID eventId, Exception exception) {

        AdminInvitationEmailDelivery delivery = findDelivery(eventId);

        long multiplier = 1L << Math.min(delivery.getAttemptCount(), 10);

        long delaySeconds = Math.min(
                initialRetryDelaySeconds * multiplier,
                3600
        );

        delivery.scheduleRetry(
                exception == null ? null : exception.getMessage(),
                Instant.now().plusSeconds(delaySeconds),
                maxAttempts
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

    private AdminInvitationEmailDelivery findDelivery(UUID eventId) {
        return repository.findById(eventId)
                .orElseThrow(() -> new IllegalStateException(
                        "Invitation email delivery not found: " + eventId
                ));
    }
}