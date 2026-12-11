package com.pm.authservice.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "auth.email-verification")
public record EmailVerificationProperties(
        String encryptionKey,
        long tokenExpiryHours,
        long resendCooldownSeconds
) {
    public EmailVerificationProperties {
        if (tokenExpiryHours < 1 || tokenExpiryHours > 168) {
            throw new IllegalArgumentException(
                    "Email verification expiry must be between 1 and 168 hours."
            );
        }

        if (resendCooldownSeconds < 1) {
            throw new IllegalArgumentException(
                    "Verification resend cooldown must be positive."
            );
        }
    }
}