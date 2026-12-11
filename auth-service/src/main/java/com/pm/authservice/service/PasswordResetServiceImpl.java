package com.pm.authservice.service;

import com.pm.authservice.config.PasswordResetProperties;
import com.pm.authservice.exception.InvalidTokenException;
import com.pm.authservice.infrastructure.outbox.OutboxService;
import com.pm.authservice.model.PasswordResetToken;
import com.pm.authservice.model.User;
import com.pm.authservice.repository.PasswordResetTokenRepository;
import com.pm.authservice.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Locale;

@Service
public class PasswordResetServiceImpl implements PasswordResetService {

    private static final String ACTION_REQUEST =
            "PASSWORD_RESET_REQUEST";

    private static final String ACTION_COMPLETE =
            "PASSWORD_RESET_COMPLETE";

    private final PasswordResetTokenRepository tokenRepository;
    private final UserRepository userRepository;
    private final PasswordResetCryptoService cryptoService;
    private final PasswordResetTokenEncryptionService encryptionService;
    private final PasswordResetProperties properties;
    private final PasswordResetRateLimitService rateLimitService;
    private final PasswordResetAuditService auditService;
    private final OutboxService outboxService;
    private final PasswordEncoder passwordEncoder;
    private final RedisRefreshTokenService refreshTokenService;

    public PasswordResetServiceImpl(
            PasswordResetTokenRepository tokenRepository,
            UserRepository userRepository,
            PasswordResetCryptoService cryptoService,
            PasswordResetTokenEncryptionService encryptionService,
            PasswordResetProperties properties,
            PasswordResetRateLimitService rateLimitService,
            PasswordResetAuditService auditService,
            OutboxService outboxService,
            PasswordEncoder passwordEncoder,
            RedisRefreshTokenService refreshTokenService
    ) {
        this.tokenRepository = tokenRepository;
        this.userRepository = userRepository;
        this.cryptoService = cryptoService;
        this.encryptionService = encryptionService;
        this.properties = properties;
        this.rateLimitService = rateLimitService;
        this.auditService = auditService;
        this.outboxService = outboxService;
        this.passwordEncoder = passwordEncoder;
        this.refreshTokenService = refreshTokenService;
    }

    @Override
    @Transactional
    public void requestPasswordReset(
            String email,
            String sourceIp
    ) {
        String normalizedEmail = normalizeEmail(email);
        String emailHash = sha256(normalizedEmail);

        if (!rateLimitService.isRequestAllowed(
                normalizedEmail,
                sourceIp
        )) {
            auditService.record(
                    null,
                    emailHash,
                    ACTION_REQUEST,
                    "THROTTLED",
                    sourceIp
            );
            return;
        }

        User user = userRepository.findByEmail(normalizedEmail)
                .filter(User::isEnabled)
                .filter(User::hasPassword)
                .orElse(null);

        if (user == null) {
            auditService.record(
                    null,
                    emailHash,
                    ACTION_REQUEST,
                    "NO_ELIGIBLE_ACCOUNT",
                    sourceIp
            );
            return;
        }

        Instant now = Instant.now();

        Instant expiresAt = now.plusSeconds(
                properties.tokenExpiryMinutes() * 60
        );

        tokenRepository.revokeActiveTokens(user.getId(), now);

        String rawToken = cryptoService.generateRawToken();
        String tokenHash = cryptoService.hashToken(rawToken);

        String encryptedToken = encryptionService.encrypt(
                rawToken,
                user.getId()
        );

        PasswordResetToken resetToken = PasswordResetToken.create(
                user.getId(),
                tokenHash,
                expiresAt
        );

        tokenRepository.save(resetToken);

        outboxService.recordPasswordResetRequested(
                user,
                encryptedToken,
                expiresAt
        );

        auditService.record(
                user.getId(),
                emailHash,
                ACTION_REQUEST,
                "QUEUED",
                sourceIp
        );
    }

    @Override
    @Transactional
    public void completePasswordReset(
            String rawToken,
            String newPassword,
            String sourceIp
    ) {
        if (!rateLimitService.isCompletionAllowed(sourceIp)) {
            auditService.record(
                    null,
                    null,
                    ACTION_COMPLETE,
                    "THROTTLED",
                    sourceIp
            );

            throw invalidResetToken();
        }

        if (rawToken == null
                || rawToken.isBlank()
                || rawToken.length() > 256) {

            auditService.record(
                    null,
                    null,
                    ACTION_COMPLETE,
                    "INVALID_TOKEN",
                    sourceIp
            );

            throw invalidResetToken();
        }

        String tokenHash = cryptoService.hashToken(rawToken);

        PasswordResetToken resetToken = tokenRepository
                .findByTokenHashForUpdate(tokenHash)
                .orElseThrow(() -> {
                    auditService.record(
                            null,
                            null,
                            ACTION_COMPLETE,
                            "INVALID_TOKEN",
                            sourceIp
                    );

                    return invalidResetToken();
                });

        Instant now = Instant.now();

        if (!resetToken.isUsableAt(
                now,
                properties.maxAttemptsPerToken()
        )) {
            auditService.record(
                    resetToken.getUserId(),
                    null,
                    ACTION_COMPLETE,
                    "EXPIRED_OR_UNUSABLE",
                    sourceIp
            );

            throw invalidResetToken();
        }

        User user = userRepository
                .findByIdAndEnabledTrue(resetToken.getUserId())
                .filter(User::hasPassword)
                .orElseThrow(this::invalidResetToken);

        resetToken.consume(now);

        user.changePassword(
                passwordEncoder.encode(newPassword)
        );

        userRepository.save(user);
        tokenRepository.save(resetToken);

        tokenRepository.revokeActiveTokens(user.getId(), now);

        refreshTokenService.deleteByUserId(user.getId());

        auditService.record(
                user.getId(),
                sha256(normalizeEmail(user.getEmail())),
                ACTION_COMPLETE,
                "SUCCESS",
                sourceIp
        );
    }

    private InvalidTokenException invalidResetToken() {
        return new InvalidTokenException(
                "The password reset request is invalid or has expired."
        );
    }

    private String normalizeEmail(String email) {
        if (email == null || email.isBlank()) {
            return "";
        }

        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            return HexFormat.of().formatHex(
                    digest.digest(
                            value.getBytes(StandardCharsets.UTF_8)
                    )
            );

        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "SHA-256 is unavailable.",
                    exception
            );
        }
    }
}
