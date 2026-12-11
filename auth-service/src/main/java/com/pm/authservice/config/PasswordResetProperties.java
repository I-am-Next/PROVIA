package com.pm.authservice.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "auth.password-reset")
public record PasswordResetProperties(
        long tokenExpiryMinutes,
        long requestCooldownSeconds,
        int maxRequestsPerHour,
        int maxAttemptsPerToken
) {
    public PasswordResetProperties {
        if (tokenExpiryMinutes < 5 || tokenExpiryMinutes > 1440) {
            throw new IllegalArgumentException(
                    "Password reset expiry must be between 5 and 1440 minutes."
            );
        }

        if (requestCooldownSeconds < 1) {
            throw new IllegalArgumentException(
                    "Password reset cooldown must be positive."
            );
        }

        if (maxRequestsPerHour < 1) {
            throw new IllegalArgumentException(
                    "Password reset hourly request limit must be positive."
            );
        }

        if (maxAttemptsPerToken < 1) {
            throw new IllegalArgumentException(
                    "Password reset token attempt limit must be positive."
            );
        }
    }
}
