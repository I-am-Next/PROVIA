package com.pm.authservice.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;

@Component
public class JwtConfig {

    public static final long ACCESS_TOKEN_EXPIRATION =
            Duration.ofMinutes(15).toMillis();

    private static final Duration DEFAULT_REFRESH_TOKEN_EXPIRATION =
            Duration.ofDays(7);

    private static final int MINIMUM_SECRET_BYTES = 32;

    private final String secret;
    private final Duration refreshTokenExpiration;
    private final String issuer;
    private final String audience;

    @Autowired
    public JwtConfig(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.refresh-token-expiration:P7D}")
            Duration refreshTokenExpiration,
            @Value("${jwt.issuer:provia-auth-service}") String issuer,
            @Value("${jwt.audience:provia-api}") String audience
    ) {
        validateSecret(secret);
        validateRefreshTokenExpiration(refreshTokenExpiration);
        validateRequiredValue(issuer, "JWT issuer");
        validateRequiredValue(audience, "JWT audience");

        this.secret = secret.trim();
        this.refreshTokenExpiration = refreshTokenExpiration;
        this.issuer = issuer.trim();
        this.audience = audience.trim();
    }

    public JwtConfig(String secret) {
        this(
                secret,
                DEFAULT_REFRESH_TOKEN_EXPIRATION,
                "provia-auth-service",
                "provia-api"
        );
    }

    private void validateSecret(String secret) {

        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException(
                    "JWT_SECRET must not be empty."
            );
        }

        String normalizedSecret = secret.trim();
        String normalizedLowerCase =
                normalizedSecret.toLowerCase(Locale.ROOT);

        if (normalizedLowerCase.startsWith("replace_with_")
                || normalizedLowerCase.equals("changeme")
                || normalizedLowerCase.equals("change_me")
                || normalizedLowerCase.equals("secret")
                || normalizedLowerCase.equals("dummy")) {

            throw new IllegalStateException(
                    "JWT_SECRET contains an insecure placeholder."
            );
        }

        int secretLength = normalizedSecret
                .getBytes(StandardCharsets.UTF_8)
                .length;

        if (secretLength < MINIMUM_SECRET_BYTES) {
            throw new IllegalStateException(
                    "JWT_SECRET must contain at least "
                            + MINIMUM_SECRET_BYTES
                            + " UTF-8 bytes for HS256."
            );
        }
    }

    private void validateRefreshTokenExpiration(Duration expiration) {

        if (expiration == null
                || expiration.isZero()
                || expiration.isNegative()) {
            throw new IllegalStateException(
                    "JWT refresh-token expiration must be positive."
            );
        }

        try {
            expiration.toMillis();
        } catch (ArithmeticException exception) {
            throw new IllegalStateException(
                    "JWT refresh-token expiration is too large.",
                    exception
            );
        }
    }

    private void validateRequiredValue(String value, String property) {

        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    property + " must not be empty."
            );
        }
    }

    public String getSecret() {
        return secret;
    }

    public Duration getRefreshTokenExpiration() {
        return refreshTokenExpiration;
    }

    public long getRefreshTokenExpirationMillis() {
        return refreshTokenExpiration.toMillis();
    }

    public String getIssuer() {
        return issuer;
    }

    public String getAudience() {
        return audience;
    }
}
