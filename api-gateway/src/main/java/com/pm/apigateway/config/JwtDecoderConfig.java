package com.pm.apigateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Set;

@Configuration
public class JwtDecoderConfig {

    private static final Set<String> ALLOWED_ROLES =
            Set.of("USER", "PROVIDER", "ADMIN");

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.issuer}")
    private String issuer;

    @Value("${jwt.audience}")
    private String audience;

    @Bean
    public ReactiveJwtDecoder jwtDecoder() {

        validateConfiguration();

        SecretKeySpec secretKey = new SecretKeySpec(
                secret.getBytes(StandardCharsets.UTF_8),
                "HmacSHA256"
        );

        NimbusReactiveJwtDecoder decoder =
                NimbusReactiveJwtDecoder.withSecretKey(secretKey)
                        .build();

        OAuth2TokenValidator<Jwt> validator =
                new DelegatingOAuth2TokenValidator<>(
                        JwtValidators.createDefaultWithIssuer(issuer),
                        this::validateAudience,
                        this::validateAccessTokenType,
                        this::validateRoles
                );

        decoder.setJwtValidator(validator);

        return decoder;
    }

    private void validateConfiguration() {

        if (secret == null
                || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException(
                    "JWT secret must contain at least 32 bytes."
            );
        }

        if (issuer == null || issuer.isBlank()) {
            throw new IllegalStateException(
                    "JWT issuer must be configured."
            );
        }

        if (audience == null || audience.isBlank()) {
            throw new IllegalStateException(
                    "JWT audience must be configured."
            );
        }
    }

    private OAuth2TokenValidatorResult validateAudience(Jwt jwt) {

        if (jwt.getAudience() != null
                && jwt.getAudience().contains(audience)) {
            return OAuth2TokenValidatorResult.success();
        }

        return failure("JWT audience is invalid.");
    }

    private OAuth2TokenValidatorResult validateAccessTokenType(
            Jwt jwt
    ) {

        if ("access".equals(jwt.getClaimAsString("type"))) {
            return OAuth2TokenValidatorResult.success();
        }

        return failure("The JWT must be an access token.");
    }

    /**
     * Validates both the new roles array and the legacy role claim.
     * If the new claim is present, it takes precedence.
     */
    private OAuth2TokenValidatorResult validateRoles(Jwt jwt) {

        Object rolesClaim = jwt.getClaims().get("roles");

        if (rolesClaim != null) {

            if (!(rolesClaim instanceof Collection<?> roles)
                    || roles.isEmpty()) {
                return failure(
                        "JWT roles claim must be a non-empty array."
                );
            }

            for (Object role : roles) {

                if (!(role instanceof String roleName)
                        || !ALLOWED_ROLES.contains(roleName)) {
                    return failure(
                            "JWT contains an invalid or unsupported role."
                    );
                }
            }

            return OAuth2TokenValidatorResult.success();
        }

        // Temporary compatibility with old single-role access tokens.
        String legacyRole = jwt.getClaimAsString("role");

        if (legacyRole != null
                && ALLOWED_ROLES.contains(legacyRole)) {
            return OAuth2TokenValidatorResult.success();
        }

        return failure(
                "JWT must contain a valid roles or legacy role claim."
        );
    }

    private OAuth2TokenValidatorResult failure(String description) {

        OAuth2Error error = new OAuth2Error(
                "invalid_token",
                description,
                null
        );

        return OAuth2TokenValidatorResult.failure(error);
    }
}