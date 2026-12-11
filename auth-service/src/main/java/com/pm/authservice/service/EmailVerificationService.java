package com.pm.authservice.service;

import com.pm.authservice.config.EmailVerificationProperties;
import com.pm.authservice.exception.ApiException;
import com.pm.authservice.infrastructure.outbox.OutboxService;
import com.pm.authservice.model.EmailVerificationToken;
import com.pm.authservice.model.User;
import com.pm.authservice.repository.EmailVerificationTokenRepository;
import com.pm.authservice.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;
import java.util.Optional;

@Service
public class EmailVerificationService {

    private static final String INVALID_TOKEN_CODE =
            "INVALID_EMAIL_VERIFICATION_TOKEN";

    private final EmailVerificationTokenRepository tokenRepository;
    private final UserRepository userRepository;
    private final EmailVerificationCryptoService cryptoService;
    private final EmailVerificationProperties properties;
    private final OutboxService outboxService;

    public EmailVerificationService(
            EmailVerificationTokenRepository tokenRepository,
            UserRepository userRepository,
            EmailVerificationCryptoService cryptoService,
            EmailVerificationProperties properties,
            OutboxService outboxService
    ) {
        this.tokenRepository = tokenRepository;
        this.userRepository = userRepository;
        this.cryptoService = cryptoService;
        this.properties = properties;
        this.outboxService = outboxService;
    }

    @Transactional
    public void issueForNewUser(User user) {
        if (user.isEmailVerified()) {
            throw new IllegalStateException(
                    "Cannot issue a verification token for a verified account."
            );
        }

        issueToken(user);
    }

    @Transactional
    public void verify(String rawToken) {

        if (rawToken == null || rawToken.isBlank()) {
            throw invalidToken();
        }

        String tokenHash = cryptoService.hashToken(rawToken);
        Instant now = Instant.now();

        EmailVerificationToken token = tokenRepository
                .findUsableTokenForUpdate(tokenHash)
                .orElseThrow(this::invalidToken);

        if (!token.isUsableAt(now)) {
            throw invalidToken();
        }

        User user = userRepository.findById(token.getUserId())
                .orElseThrow(this::invalidToken);

        token.consume(now);
        user.markEmailVerified();

        tokenRepository.save(token);
        userRepository.save(user);

        tokenRepository.revokeActiveTokens(user.getId(), now);
    }

    @Transactional
    public void resend(String email) {

        if (email == null || email.isBlank()) {
            return;
        }

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);

        Optional<User> optionalUser =
                userRepository.findByEmail(normalizedEmail);

        if (optionalUser.isEmpty()) {
            return;
        }

        User user = optionalUser.get();

        if (!user.isEnabled() || user.isEmailVerified()) {
            return;
        }

        Instant now = Instant.now();

        Optional<EmailVerificationToken> latestToken =
                tokenRepository.findFirstByUserIdOrderByCreatedAtDesc(
                        user.getId()
                );

        if (latestToken.isPresent()) {
            Instant nextAllowed = latestToken.get()
                    .getCreatedAt()
                    .plusSeconds(properties.resendCooldownSeconds());

            if (now.isBefore(nextAllowed)) {
                return;
            }
        }

        tokenRepository.revokeActiveTokens(user.getId(), now);

        issueToken(user);
    }

    private void issueToken(User user) {

        Instant now = Instant.now();

        String rawToken = cryptoService.generateRawToken();
        String tokenHash = cryptoService.hashToken(rawToken);

        String encryptedToken = cryptoService.encryptToken(
                rawToken,
                user.getId()
        );

        Instant expiresAt = now.plusSeconds(
                properties.tokenExpiryHours() * 3600
        );

        EmailVerificationToken verificationToken =
                EmailVerificationToken.create(
                        user.getId(),
                        tokenHash,
                        expiresAt
                );

        tokenRepository.save(verificationToken);

        outboxService.recordEmailVerificationRequested(
                user,
                encryptedToken,
                expiresAt
        );
    }

    private ApiException invalidToken() {
        return new ApiException(
                INVALID_TOKEN_CODE,
                "The verification link is invalid or has expired."
        );
    }
}