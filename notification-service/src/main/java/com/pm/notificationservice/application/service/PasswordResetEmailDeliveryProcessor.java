package com.pm.notificationservice.application.service;

import com.pm.notificationservice.config.PasswordResetEmailProperties;
import com.pm.notificationservice.delivery.dto.PasswordResetEmailData;
import com.pm.notificationservice.delivery.security.PasswordResetTokenDecryptionService;
import com.pm.notificationservice.domain.model.PasswordResetEmailDelivery;
import com.pm.notificationservice.domain.model.PasswordResetEmailDeliveryStatus;
import com.pm.notificationservice.domain.repository.PasswordResetEmailDeliveryRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.Instant;

@Service
public class PasswordResetEmailDeliveryProcessor {

    private final PasswordResetEmailService emailService;
    private final PasswordResetTokenDecryptionService decryptionService;
    private final PasswordResetEmailProperties properties;
    private final PasswordResetEmailDeliveryRepository repository;

    public PasswordResetEmailDeliveryProcessor(
            PasswordResetEmailService emailService,
            PasswordResetTokenDecryptionService decryptionService,
            PasswordResetEmailProperties properties,
            PasswordResetEmailDeliveryRepository repository
    ) {
        this.emailService = emailService;
        this.decryptionService = decryptionService;
        this.properties = properties;
        this.repository = repository;
    }

    public void send(PasswordResetEmailDelivery claimedDelivery) {
        PasswordResetEmailDelivery delivery = repository
                .findById(claimedDelivery.getEventId())
                .orElseThrow(() -> new IllegalStateException(
                        "Password reset email delivery no longer exists: "
                                + claimedDelivery.getEventId()
                ));

        if (delivery.getStatus()
                != PasswordResetEmailDeliveryStatus.PROCESSING) {
            throw new IllegalStateException(
                    "Password reset email delivery is not in PROCESSING state."
            );
        }

        if (!delivery.getExpiresAt().isAfter(Instant.now())) {
            throw new PasswordResetDeliveryExpiredException(
                    "Password reset token expired before email submission."
            );
        }

        if (delivery.getEncryptedToken() == null
                || delivery.getEncryptedToken().isBlank()) {
            throw new IllegalStateException(
                    "Password reset token is unavailable for email delivery."
            );
        }

        String rawToken = decryptionService.decrypt(
                delivery.getEncryptedToken(),
                delivery.getUserId()
        );

        String resetUrl = UriComponentsBuilder
                .fromUriString(properties.frontendBaseUrl())
                .path(properties.resetPath())
                .queryParam("token", rawToken)
                .build()
                .encode()
                .toUriString();

        emailService.sendPasswordResetEmail(
                new PasswordResetEmailData(
                        delivery.getRecipientEmail(),
                        delivery.getRecipientName(),
                        resetUrl,
                        delivery.getExpiresAt()
                )
        );
    }

    public static class PasswordResetDeliveryExpiredException
            extends RuntimeException {

        public PasswordResetDeliveryExpiredException(String message) {
            super(message);
        }
    }
}
