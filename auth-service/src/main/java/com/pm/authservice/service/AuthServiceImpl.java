package com.pm.authservice.service;

import com.pm.authservice.dto.GoogleIdentityClaims;
import com.pm.authservice.dto.request.LoginRequest;
import com.pm.authservice.dto.request.RegisterUserRequest;
import com.pm.authservice.dto.response.AuthResponse;
import com.pm.authservice.dto.response.RegistrationResponse;
import com.pm.authservice.exception.ApiException;
import com.pm.authservice.exception.GoogleAccountLinkRequiredException;
import com.pm.authservice.exception.InvalidCredentialsException;
import com.pm.authservice.exception.InvalidTokenException;
import com.pm.authservice.infrastructure.outbox.OutboxService;
import com.pm.authservice.model.IdentityProvider;
import com.pm.authservice.model.User;
import com.pm.authservice.model.UserIdentity;
import com.pm.authservice.repository.UserIdentityRepository;
import com.pm.authservice.repository.UserRepository;
import com.pm.authservice.util.JwtUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

@Service
public class AuthServiceImpl implements AuthService {

    private static final Logger log =
            LoggerFactory.getLogger(AuthServiceImpl.class);

    private final UserRegistrationService userRegistrationService;
    private final UserRepository userRepository;
    private final UserIdentityRepository userIdentityRepository;
    private final GoogleOidcTokenValidator googleOidcTokenValidator;
    private final OutboxService outboxService;
    private final BCryptPasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final RedisRefreshTokenService redisRefreshTokenService;

    public AuthServiceImpl(
            UserRegistrationService userRegistrationService,
            UserRepository userRepository,
            UserIdentityRepository userIdentityRepository,
            GoogleOidcTokenValidator googleOidcTokenValidator,
            OutboxService outboxService,
            BCryptPasswordEncoder passwordEncoder,
            JwtUtil jwtUtil,
            RedisRefreshTokenService redisRefreshTokenService
    ) {
        this.userRegistrationService = userRegistrationService;
        this.userRepository = userRepository;
        this.userIdentityRepository = userIdentityRepository;
        this.googleOidcTokenValidator = googleOidcTokenValidator;
        this.outboxService = outboxService;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.redisRefreshTokenService = redisRefreshTokenService;
    }

    @Override
    public RegistrationResponse registerUser(RegisterUserRequest request) {

        String encodedPassword =
                passwordEncoder.encode(request.password());

        User user = userRegistrationService.register(
                request,
                encodedPassword
        );

        log.info(
                "User registered. Email verification required. userId={}",
                user.getId()
        );

        return new RegistrationResponse(
                user.getId(),
                user.getEmail(),
                true,
                "Registration successful. Please verify your email before signing in."
        );
    }

    @Override
    public AuthResponse loginUser(LoginRequest request) {

        String normalizedEmail = request.email()
                .trim()
                .toLowerCase(Locale.ROOT);

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> {
                    log.warn("Login failed - user not found");
                    return new InvalidCredentialsException();
                });

        if (!user.isEnabled()) {
            throw new InvalidCredentialsException();
        }

        if (!user.hasPassword()
                || !passwordEncoder.matches(
                request.password(),
                user.getPassword()
        )) {
            log.warn("Login failed - invalid password");
            throw new InvalidCredentialsException();
        }

        if (!user.isEmailVerified()) {
            throw new ApiException(
                    "EMAIL_NOT_VERIFIED",
                    "Please verify your email address before signing in."
            );
        }

        log.info(
                "User logged in successfully: userId={}",
                user.getId()
        );

        return generateAndSaveTokens(user);
    }

    @Override
    @Transactional
    public AuthResponse authenticateWithGoogle(String idToken) {

        GoogleIdentityClaims googleIdentity =
                googleOidcTokenValidator.validate(idToken);

        UserIdentity existingIdentity =
                userIdentityRepository
                        .findByProviderAndProviderSubject(
                                IdentityProvider.GOOGLE,
                                googleIdentity.subject()
                        )
                        .orElse(null);

        // Existing Google identity: authenticate only.
        // Do not create another registration event.
        if (existingIdentity != null) {

            User existingUser = existingIdentity.getUser();

            if (!existingUser.isEnabled()) {
                throw new InvalidCredentialsException();
            }

            if (!existingUser.isEmailVerified()) {
                throw new InvalidCredentialsException();
            }

            log.info(
                    "Google login successful. userId={}",
                    existingUser.getId()
            );

            return generateAndSaveTokens(existingUser);
        }

        // Never automatically link an existing password account by email.
        if (userRepository.existsByEmail(googleIdentity.email())) {
            throw new GoogleAccountLinkRequiredException();
        }

        User newUser = User.registerGoogle(
                googleIdentity.fullName(),
                googleIdentity.email()
        );

        User savedUser = userRepository.saveAndFlush(newUser);

        UserIdentity identity = UserIdentity.linkGoogle(
                savedUser,
                googleIdentity.subject()
        );

        userIdentityRepository.save(identity);

        // Keep the registration event in the same database transaction.
        // The outbox publisher will deliver it to User Service.
        outboxService.recordUserRegistered(savedUser);

        log.info(
                "Google account registered and USER_REGISTERED event recorded. userId={}",
                savedUser.getId()
        );

        return generateAndSaveTokens(savedUser);
    }

    @Override
    public AuthResponse refreshToken(String refreshToken) {

        log.info("Refresh token attempt");

        if (!jwtUtil.validateRefreshToken(refreshToken)) {
            throw new InvalidTokenException(
                    "Invalid or expired refresh token"
            );
        }

        String tokenSubject =
                jwtUtil.getUserIdFromToken(refreshToken);

        String storedUserId =
                redisRefreshTokenService.getUserId(refreshToken);

        if (storedUserId == null) {
            throw new InvalidTokenException(
                    "Refresh token not found"
            );
        }

        if (!tokenSubject.equals(storedUserId)) {
            throw new InvalidTokenException(
                    "Refresh token identity mismatch"
            );
        }

        UUID userId;

        try {
            userId = UUID.fromString(tokenSubject);
        } catch (IllegalArgumentException exception) {
            throw new InvalidTokenException(
                    "Invalid refresh token subject"
            );
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new InvalidTokenException("User not found")
                );

        if (!user.isEnabled()) {
            throw new InvalidTokenException(
                    "Account is disabled"
            );
        }

        if (!user.isEmailVerified()) {
            redisRefreshTokenService.delete(refreshToken);

            throw new InvalidTokenException(
                    "Email verification is required before refreshing tokens."
            );
        }

        String newAccessToken = jwtUtil.generateAccessToken(
                user.getId().toString(),
                user.getEmail(),
                user.getRoles(),
                user.getTokenVersion()
        );

        String newRefreshToken = jwtUtil.generateRefreshToken(
                user.getId().toString()
        );

        boolean rotated = redisRefreshTokenService.rotate(
                refreshToken,
                newRefreshToken,
                user.getId(),
                jwtUtil.getRefreshTokenExpirationMillis()
        );

        if (!rotated) {
            throw new InvalidTokenException(
                    "Refresh token is no longer valid"
            );
        }

        log.info(
                "Tokens refreshed for userId={}",
                user.getId()
        );

        return new AuthResponse(
                newAccessToken,
                newRefreshToken
        );
    }

    private AuthResponse generateAndSaveTokens(User user) {

        String accessToken = jwtUtil.generateAccessToken(
                user.getId().toString(),
                user.getEmail(),
                user.getRoles(),
                user.getTokenVersion()
        );

        String refreshToken = jwtUtil.generateRefreshToken(
                user.getId().toString()
        );

        redisRefreshTokenService.store(
                refreshToken,
                user.getId(),
                jwtUtil.getRefreshTokenExpirationMillis()
        );

        return new AuthResponse(
                accessToken,
                refreshToken
        );
    }

    @Override
    public void logout(String refreshToken) {
        log.info("Logout request");
        redisRefreshTokenService.delete(refreshToken);
    }

    @Override
    @Transactional
    public void logoutAll(UUID userId) {

        log.info(
                "Logging out all sessions for userId={}",
                userId
        );

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new InvalidTokenException("User not found")
                );

        user.invalidateAccessTokens();
        userRepository.save(user);

        redisRefreshTokenService.deleteByUserId(userId);
    }
}