package com.pm.notificationservice.config;

import jakarta.annotation.PostConstruct;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;

import java.util.Base64;

@ConfigurationProperties(prefix = "notification.password-reset-email")
public record PasswordResetEmailProperties(
        String encryptionKey,
        String frontendBaseUrl,
        String resetPath,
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
                    "Password reset email encryption key is not configured."
            );
        }

        if (!StringUtils.hasText(frontendBaseUrl)) {
            throw new IllegalStateException(
                    "Password reset frontend URL is not configured."
            );
        }

        if (!StringUtils.hasText(resetPath)) {
            throw new IllegalStateException(
                    "Password reset frontend path is not configured."
            );
        }

        try {
            byte[] decoded = Base64.getDecoder().decode(encryptionKey);

            if (decoded.length != 32) {
                throw new IllegalStateException(
                        "Password reset email encryption key must contain exactly 32 bytes."
                );
            }
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException(
                    "Password reset email encryption key must be valid Base64.",
                    exception
            );
        }

        if (delivery == null
                || delivery.publishDelay() < 1000
                || delivery.batchSize() < 1
                || delivery.claimTimeoutSeconds() < 30
                || delivery.maxAttempts() < 1
                || delivery.initialRetryDelaySeconds() < 1) {
            throw new IllegalStateException(
                    "Password reset email delivery settings are invalid."
            );
        }
    }
}
