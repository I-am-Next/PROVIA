package com.pm.notificationservice.config;

import jakarta.annotation.PostConstruct;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;

import java.util.Base64;

@ConfigurationProperties(prefix = "notification.admin-invitation")
public record AdminInvitationEmailProperties(
        String encryptionKey,
        String frontendBaseUrl,
        String acceptancePath
) {

    @PostConstruct
    public void validate() {
        if (!StringUtils.hasText(encryptionKey)) {
            throw new IllegalStateException(
                    "Admin invitation encryption key is not configured."
            );
        }

        if (!StringUtils.hasText(frontendBaseUrl)) {
            throw new IllegalStateException(
                    "Admin invitation frontend URL is not configured."
            );
        }

        if (!StringUtils.hasText(acceptancePath)) {
            throw new IllegalStateException(
                    "Admin invitation acceptance path is not configured."
            );
        }

        try {
            byte[] decoded = Base64.getDecoder().decode(encryptionKey);

            if (decoded.length != 32) {
                throw new IllegalStateException(
                        "Admin invitation encryption key must contain exactly 32 bytes."
                );
            }
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException(
                    "Admin invitation encryption key must be valid Base64.",
                    ex
            );
        }
    }
}
