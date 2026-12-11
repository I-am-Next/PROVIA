package com.pm.notificationservice.delivery.security;

import com.pm.notificationservice.config.UserEmailVerificationProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class UserEmailVerificationTokenDecryptionServiceTest {

    private static final String VERSION = "v1";

    private byte[] key;
    private UserEmailVerificationTokenDecryptionService service;

    @BeforeEach
    void setUp() {
        key = new byte[32];
        new SecureRandom().nextBytes(key);

        UserEmailVerificationProperties properties =
                new UserEmailVerificationProperties(
                        Base64.getEncoder().encodeToString(key),
                        "http://localhost:3000",
                        "/verify-email",
                        5000,
                        20,
                        300,
                        8,
                        30
                );

        service = new UserEmailVerificationTokenDecryptionService(properties);
    }

    @Test
    void shouldDecryptValidVerificationToken() throws Exception {

        UUID userId = UUID.randomUUID();
        String rawToken = "secure-random-verification-token";

        String encrypted = encrypt(rawToken, userId);

        String decrypted = service.decrypt(encrypted, userId);

        assertEquals(rawToken, decrypted);
    }

    @Test
    void shouldRejectTokenEncryptedForAnotherUser() throws Exception {

        UUID originalUserId = UUID.randomUUID();
        UUID anotherUserId = UUID.randomUUID();

        String encrypted = encrypt(
                "secure-random-verification-token",
                originalUserId
        );

        assertThrows(
                IllegalStateException.class,
                () -> service.decrypt(encrypted, anotherUserId)
        );
    }

    @Test
    void shouldRejectTamperedCiphertext() throws Exception {

        UUID userId = UUID.randomUUID();

        String encrypted = encrypt("original-token", userId);
        String[] parts = encrypted.split(":", 3);

        byte[] ciphertext = Base64.getDecoder().decode(parts[2]);
        ciphertext[0] ^= 1;

        String tampered = VERSION
                + ":" + parts[1]
                + ":" + Base64.getEncoder().encodeToString(ciphertext);

        assertThrows(
                IllegalStateException.class,
                () -> service.decrypt(tampered, userId)
        );
    }

    @Test
    void shouldRejectInvalidEncryptedTokenFormat() {

        assertThrows(
                IllegalStateException.class,
                () -> service.decrypt("invalid-token", UUID.randomUUID())
        );
    }

    private String encrypt(String rawToken, UUID userId) throws Exception {

        byte[] iv = new byte[12];
        new SecureRandom().nextBytes(iv);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");

        cipher.init(
                Cipher.ENCRYPT_MODE,
                new SecretKeySpec(key, "AES"),
                new GCMParameterSpec(128, iv)
        );

        cipher.updateAAD(
                userId.toString().getBytes(StandardCharsets.UTF_8)
        );

        byte[] ciphertext = cipher.doFinal(
                rawToken.getBytes(StandardCharsets.UTF_8)
        );

        return VERSION
                + ":" + Base64.getEncoder().encodeToString(iv)
                + ":" + Base64.getEncoder().encodeToString(ciphertext);
    }
}