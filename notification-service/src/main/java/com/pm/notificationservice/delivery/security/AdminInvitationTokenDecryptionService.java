package com.pm.notificationservice.delivery.security;

import com.pm.notificationservice.config.AdminInvitationEmailProperties;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Base64;
import java.util.UUID;

@Component
public class AdminInvitationTokenDecryptionService {

    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final String VERSION = "v1";
    private static final int IV_LENGTH = 12;
    private static final int TAG_LENGTH_BITS = 128;

    private final SecretKeySpec secretKey;

    public AdminInvitationTokenDecryptionService(
            AdminInvitationEmailProperties properties
    ) {
        byte[] key = Base64.getDecoder().decode(
                properties.encryptionKey()
        );

        this.secretKey = new SecretKeySpec(key, "AES");
    }

    public String decrypt(
            String encryptedToken,
            UUID invitationId
    ) {
        if (encryptedToken == null || encryptedToken.isBlank()) {
            throw new IllegalArgumentException(
                    "Encrypted invitation token is required."
            );
        }

        if (invitationId == null) {
            throw new IllegalArgumentException(
                    "Invitation ID is required for token decryption."
            );
        }

        try {
            String[] parts = encryptedToken.split(":", 3);

            if (parts.length != 3 || !VERSION.equals(parts[0])) {
                throw new IllegalArgumentException(
                        "Unsupported encrypted invitation token format."
                );
            }

            byte[] iv = Base64.getDecoder().decode(parts[1]);
            byte[] ciphertext = Base64.getDecoder().decode(parts[2]);

            if (iv.length != IV_LENGTH) {
                throw new IllegalArgumentException(
                        "Invalid invitation token initialization vector."
                );
            }

            Cipher cipher = Cipher.getInstance(ALGORITHM);

            cipher.init(
                    Cipher.DECRYPT_MODE,
                    secretKey,
                    new GCMParameterSpec(TAG_LENGTH_BITS, iv)
            );

            cipher.updateAAD(
                    invitationId.toString().getBytes(StandardCharsets.UTF_8)
            );

            byte[] decrypted = cipher.doFinal(ciphertext);

            return new String(decrypted, StandardCharsets.UTF_8);

        } catch (GeneralSecurityException | IllegalArgumentException ex) {
            throw new IllegalStateException(
                    "Unable to decrypt administrator invitation token.",
                    ex
            );
        }
    }
}
