package com.pm.notificationservice.application.service.impl;

import com.pm.contracts.admin.AdminInvitationEmailRequestedEvent;
import com.pm.notificationservice.application.service.AdminInvitationEmailDeliveryService;
import com.pm.notificationservice.domain.model.AdminInvitationEmailDelivery;
import com.pm.notificationservice.domain.repository.AdminInvitationEmailDeliveryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;

@Service
public class AdminInvitationEmailDeliveryServiceImpl
        implements AdminInvitationEmailDeliveryService {

    private final AdminInvitationEmailDeliveryRepository repository;

    public AdminInvitationEmailDeliveryServiceImpl(
            AdminInvitationEmailDeliveryRepository repository
    ) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public void registerDelivery(AdminInvitationEmailRequestedEvent event) {

        validate(event);

        if (repository.existsById(event.eventId())) {
            return;
        }

        if (!event.expiresAt().isAfter(Instant.now())) {
            return;
        }

        AdminInvitationEmailDelivery delivery =
                AdminInvitationEmailDelivery.create(
                        event.eventId(),
                        event.aggregateId(),
                        event.recipientEmail().trim(),
                        event.recipientName().trim(),
                        event.expiresAt(),
                        event.encryptedToken()
                );

        repository.save(delivery);
    }

    private void validate(AdminInvitationEmailRequestedEvent event) {

        if (event == null) {
            throw new IllegalArgumentException(
                    "Administrator invitation event is required."
            );
        }

        if (event.eventId() == null
                || event.aggregateId() == null
                || event.expiresAt() == null) {
            throw new IllegalArgumentException(
                    "Administrator invitation event identifiers and expiry are required."
            );
        }

        if (!StringUtils.hasText(event.recipientEmail())
                || !StringUtils.hasText(event.recipientName())
                || !StringUtils.hasText(event.encryptedToken())) {
            throw new IllegalArgumentException(
                    "Administrator invitation recipient and encrypted token are required."
            );
        }
    }
}
