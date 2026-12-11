package com.pm.notificationservice.application.service;

import com.pm.notificationservice.config.AdminInvitationEmailProperties;
import com.pm.notificationservice.delivery.dto.AdminInvitationEmailData;
import com.pm.notificationservice.delivery.security.AdminInvitationTokenDecryptionService;
import com.pm.notificationservice.domain.model.AdminInvitationDeliveryStatus;
import com.pm.notificationservice.domain.model.AdminInvitationEmailDelivery;
import com.pm.notificationservice.domain.repository.AdminInvitationEmailDeliveryRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.Instant;

@Service
public class AdminInvitationEmailDeliveryProcessor {

    private final AdminInvitationEmailService emailService;
    private final AdminInvitationTokenDecryptionService tokenDecryptionService;
    private final AdminInvitationEmailProperties properties;
    private final AdminInvitationEmailDeliveryRepository repository;

    public AdminInvitationEmailDeliveryProcessor(
            AdminInvitationEmailService emailService,
            AdminInvitationTokenDecryptionService tokenDecryptionService,
            AdminInvitationEmailProperties properties,
            AdminInvitationEmailDeliveryRepository repository
    ) {
        this.emailService = emailService;
        this.tokenDecryptionService = tokenDecryptionService;
        this.properties = properties;
        this.repository = repository;
    }

    public void send(AdminInvitationEmailDelivery claimedDelivery) {

        AdminInvitationEmailDelivery delivery = repository
                .findById(claimedDelivery.getEventId())
                .orElseThrow(() -> new IllegalStateException(
                        "Invitation email delivery no longer exists: "
                                + claimedDelivery.getEventId()
                ));

        if (delivery.getStatus() == AdminInvitationDeliveryStatus.CANCELLED) {
            throw new InvitationDeliveryCancelledException(
                    "Invitation was revoked before email submission."
            );
        }

        if (delivery.getStatus() != AdminInvitationDeliveryStatus.PROCESSING) {
            throw new IllegalStateException(
                    "Invitation email delivery is not in PROCESSING state."
            );
        }

        if (!delivery.getExpiresAt().isAfter(Instant.now())) {
            throw new InvitationDeliveryExpiredException(
                    "Administrator invitation expired before email submission."
            );
        }

        if (delivery.getEncryptedToken() == null
                || delivery.getEncryptedToken().isBlank()) {
            throw new IllegalStateException(
                    "Invitation token is unavailable for email delivery."
            );
        }

        String rawToken = tokenDecryptionService.decrypt(
                delivery.getEncryptedToken(),
                delivery.getInvitationId()
        );

        String invitationUrl = UriComponentsBuilder
                .fromUriString(properties.frontendBaseUrl())
                .path(properties.acceptancePath())
                .queryParam("token", rawToken)
                .build()
                .encode()
                .toUriString();

        emailService.sendInvitation(
                new AdminInvitationEmailData(
                        delivery.getRecipientEmail(),
                        delivery.getRecipientName(),
                        invitationUrl,
                        delivery.getExpiresAt()
                )
        );
    }

    public static class InvitationDeliveryExpiredException
            extends RuntimeException {

        public InvitationDeliveryExpiredException(String message) {
            super(message);
        }
    }

    public static class InvitationDeliveryCancelledException
            extends RuntimeException {

        public InvitationDeliveryCancelledException(String message) {
            super(message);
        }
    }
}