package com.pm.notificationservice.application.service;

import com.pm.notificationservice.config.UserEmailVerificationProperties;
import com.pm.notificationservice.delivery.dto.UserEmailVerificationEmailData;
import com.pm.notificationservice.delivery.security.UserEmailVerificationTokenDecryptionService;
import com.pm.notificationservice.domain.model.UserEmailVerificationDelivery;
import com.pm.notificationservice.domain.model.UserEmailVerificationDeliveryStatus;
import com.pm.notificationservice.domain.repository.UserEmailVerificationDeliveryRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.Instant;

@Service
public class UserEmailVerificationDeliveryProcessor {

    private final UserEmailVerificationEmailService emailService;
    private final UserEmailVerificationTokenDecryptionService decryptionService;
    private final UserEmailVerificationProperties properties;
    private final UserEmailVerificationDeliveryRepository repository;

    public UserEmailVerificationDeliveryProcessor(
            UserEmailVerificationEmailService emailService,
            UserEmailVerificationTokenDecryptionService decryptionService,
            UserEmailVerificationProperties properties,
            UserEmailVerificationDeliveryRepository repository
    ) {
        this.emailService = emailService;
        this.decryptionService = decryptionService;
        this.properties = properties;
        this.repository = repository;
    }

    public void send(UserEmailVerificationDelivery claimedDelivery) {

        UserEmailVerificationDelivery delivery = repository
                .findById(claimedDelivery.getEventId())
                .orElseThrow(() -> new IllegalStateException(
                        "Verification email delivery no longer exists: "
                                + claimedDelivery.getEventId()
                ));

        if (delivery.getStatus()
                != UserEmailVerificationDeliveryStatus.PROCESSING) {
            throw new IllegalStateException(
                    "Verification email delivery is not in PROCESSING state."
            );
        }

        if (!delivery.getExpiresAt().isAfter(Instant.now())) {
            throw new VerificationDeliveryExpiredException(
                    "Verification token expired before email submission."
            );
        }

        if (delivery.getEncryptedToken() == null
                || delivery.getEncryptedToken().isBlank()) {
            throw new IllegalStateException(
                    "Verification token is unavailable for email delivery."
            );
        }

        String rawToken = decryptionService.decrypt(
                delivery.getEncryptedToken(),
                delivery.getUserId()
        );

        String verificationUrl = UriComponentsBuilder
                .fromUriString(properties.frontendBaseUrl())
                .path(properties.verificationPath())
                .queryParam("token", rawToken)
                .build()
                .encode()
                .toUriString();

        emailService.sendVerificationEmail(
                new UserEmailVerificationEmailData(
                        delivery.getRecipientEmail(),
                        delivery.getRecipientName(),
                        verificationUrl,
                        delivery.getExpiresAt()
                )
        );
    }

    public static class VerificationDeliveryExpiredException
            extends RuntimeException {

        public VerificationDeliveryExpiredException(String message) {
            super(message);
        }
    }
}