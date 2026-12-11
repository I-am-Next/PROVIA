package com.pm.notificationservice.config;

import jakarta.annotation.PostConstruct;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;

import java.util.Base64;

@ConfigurationProperties(prefix = "notification.user-email-verification")
public record UserEmailVerificationProperties(
        String encryptionKey,
        String frontendBaseUrl,
        String verificationPath,
        Delivery delivery
) {

    public record Delivery(
            long publishDelay,
            int batchSize,
            long claimTimeoutSeconds,
            int maxAttempts,
            long initialRetryDelaySeconds
    ) {
    }

    @PostConstruct
    public void validate() {
        if (!StringUtils.hasText(encryptionKey)) {
            throw new IllegalStateException(
                    "User email verification encryption key is not configured."
            );
        }

        if (!StringUtils.hasText(frontendBaseUrl)) {
            throw new IllegalStateException(
                    "User email verification frontend URL is not configured."
            );
        }

        if (!StringUtils.hasText(verificationPath)) {
            throw new IllegalStateException(
                    "User email verification path is not configured."
            );
        }

        try {
            byte[] decoded = Base64.getDecoder().decode(encryptionKey);

            if (decoded.length != 32) {
                throw new IllegalStateException(
                        "User email verification encryption key must contain exactly 32 bytes."
                );
            }
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException(
                    "User email verification encryption key must be valid Base64.",
                    ex
            );
        }

        if (delivery == null
                || delivery.publishDelay() < 1000
                || delivery.batchSize() < 1
                || delivery.claimTimeoutSeconds() < 30
                || delivery.maxAttempts() < 1
                || delivery.initialRetryDelaySeconds() < 1) {
            throw new IllegalStateException(
                    "User email verification delivery settings are invalid."
            );
        }
    }
}
