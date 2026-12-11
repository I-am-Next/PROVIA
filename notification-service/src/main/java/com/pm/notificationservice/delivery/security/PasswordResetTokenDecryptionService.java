package com.pm.notificationservice.delivery.security;

import com.pm.notificationservice.config.PasswordResetEmailProperties;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Base64;
import java.util.UUID;

@Component
public class PasswordResetTokenDecryptionService {

    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final String VERSION = "v1";
    private static final int IV_LENGTH = 12;
    private static final int TAG_LENGTH_BITS = 128;

    private final SecretKeySpec secretKey;

    public PasswordResetTokenDecryptionService(
            PasswordResetEmailProperties properties
    ) {
        byte[] key = Base64.getDecoder().decode(
                properties.encryptionKey()
        );

        this.secretKey = new SecretKeySpec(key, "AES");
    }

    public String decrypt(
            String encryptedToken,
            UUID userId
    ) {
        if (encryptedToken == null || encryptedToken.isBlank()
                || userId == null) {
            throw new IllegalArgumentException(
                    "Encrypted token and user ID are required."
            );
        }

        String[] parts = encryptedToken.split(":", 3);

        if (parts.length != 3 || !VERSION.equals(parts[0])) {
            throw new IllegalArgumentException(
                    "Unsupported encrypted password reset token format."
            );
        }

        try {
            byte[] iv = Base64.getDecoder().decode(parts[1]);
            byte[] ciphertext = Base64.getDecoder().decode(parts[2]);

            if (iv.length != IV_LENGTH) {
                throw new IllegalArgumentException(
                        "Invalid password reset token IV."
                );
            }

            Cipher cipher = Cipher.getInstance(ALGORITHM);

            cipher.init(
                    Cipher.DECRYPT_MODE,
                    secretKey,
                    new GCMParameterSpec(TAG_LENGTH_BITS, iv)
            );

            cipher.updateAAD(
                    userId.toString().getBytes(StandardCharsets.UTF_8)
            );

            return new String(
                    cipher.doFinal(ciphertext),
                    StandardCharsets.UTF_8
            );

        } catch (GeneralSecurityException | IllegalArgumentException exception) {
            throw new IllegalStateException(
                    "Unable to decrypt password reset token.",
                    exception
            );
        }
    }
}
