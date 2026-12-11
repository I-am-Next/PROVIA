package com.pm.authservice.service;

import com.pm.authservice.config.PasswordResetEncryptionProperties;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.UUID;

@Component
public class PasswordResetTokenEncryptionService {

    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final String VERSION = "v1";
    private static final int IV_LENGTH = 12;
    private static final int TAG_LENGTH_BITS = 128;

    private final SecureRandom secureRandom = new SecureRandom();
    private final SecretKeySpec secretKey;

    public PasswordResetTokenEncryptionService(
            PasswordResetEncryptionProperties properties
    ) {
        byte[] key = Base64.getDecoder().decode(
                properties.encryptionKey()
        );

        this.secretKey = new SecretKeySpec(key, "AES");
    }

    public String encrypt(String rawToken, UUID userId) {
        if (rawToken == null || rawToken.isBlank() || userId == null) {
            throw new IllegalArgumentException(
                    "Token and user ID are required for encryption."
            );
        }

        try {
            byte[] iv = new byte[IV_LENGTH];
            secureRandom.nextBytes(iv);

            Cipher cipher = Cipher.getInstance(ALGORITHM);

            cipher.init(
                    Cipher.ENCRYPT_MODE,
                    secretKey,
                    new GCMParameterSpec(TAG_LENGTH_BITS, iv)
            );

            cipher.updateAAD(
                    userId.toString().getBytes(StandardCharsets.UTF_8)
            );

            byte[] encrypted = cipher.doFinal(
                    rawToken.getBytes(StandardCharsets.UTF_8)
            );

            return VERSION + ":"
                    + Base64.getEncoder().encodeToString(iv) + ":"
                    + Base64.getEncoder().encodeToString(encrypted);

        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException(
                    "Unable to encrypt password reset token.",
                    exception
            );
        }
    }
}
