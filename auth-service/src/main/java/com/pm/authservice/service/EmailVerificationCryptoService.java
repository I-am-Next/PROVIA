package com.pm.authservice.service;

import com.pm.authservice.config.EmailVerificationProperties;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

@Component
public class EmailVerificationCryptoService {

    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final String VERSION = "v1";
    private static final int IV_LENGTH = 12;
    private static final int TAG_LENGTH_BITS = 128;
    private static final int TOKEN_BYTES = 32;

    private final SecureRandom secureRandom = new SecureRandom();
    private final SecretKeySpec secretKey;

    public EmailVerificationCryptoService(
            EmailVerificationProperties properties
    ) {
        try {
            byte[] key = Base64.getDecoder().decode(
                    properties.encryptionKey()
            );

            if (key.length != 32) {
                throw new IllegalArgumentException(
                        "Email verification encryption key must be 32 bytes."
                );
            }

            this.secretKey = new SecretKeySpec(key, "AES");

        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException(
                    "AUTH_EMAIL_VERIFICATION_ENCRYPTION_KEY must be a valid Base64-encoded 32-byte key.",
                    exception
            );
        }
    }

    public String generateRawToken() {
        byte[] token = new byte[TOKEN_BYTES];
        secureRandom.nextBytes(token);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(token);
    }

    public String hashToken(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new IllegalArgumentException(
                    "Verification token is required."
            );
        }

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            return HexFormat.of().formatHex(
                    digest.digest(rawToken.getBytes(StandardCharsets.UTF_8))
            );

        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException(
                    "Unable to hash email verification token.",
                    exception
            );
        }
    }

    public String encryptToken(
            String rawToken,
            UUID userId
    ) {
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
                    "Unable to encrypt email verification token.",
                    exception
            );
        }
    }
}