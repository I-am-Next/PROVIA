package com.pm.authservice.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Base64;

@ConfigurationProperties(prefix = "auth.password-reset-encryption")
public record PasswordResetEncryptionProperties(
        String encryptionKey
) {
    public PasswordResetEncryptionProperties {
        if (encryptionKey == null || encryptionKey.isBlank()) {
            throw new IllegalStateException(
                    "AUTH_PASSWORD_RESET_ENCRYPTION_KEY is not configured."
            );
        }

        try {
            byte[] decodedKey = Base64.getDecoder().decode(encryptionKey);

            if (decodedKey.length != 32) {
                throw new IllegalStateException(
                        "Password reset encryption key must contain exactly 32 bytes."
                );
            }
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException(
                    "AUTH_PASSWORD_RESET_ENCRYPTION_KEY must be valid Base64.",
                    exception
            );
        }
    }
}
