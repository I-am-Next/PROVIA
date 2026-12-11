package com.pm.servicecatalog.security;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSVerifier;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.util.Collection;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

@Component
public class JwtUtil {

    private static final long CLOCK_SKEW_MILLIS = 60_000L;
    private static final int MAX_TOKEN_LENGTH = 8192;

    private static final Pattern ROLE_PATTERN =
            Pattern.compile("[A-Z][A-Z0-9_]{0,63}");

    private final byte[] secretBytes;
    private final String issuer;
    private final String audience;

    public JwtUtil(
            @Value("${jwt.secret}") String jwtSecret,
            @Value("${jwt.issuer:provia-auth-service}") String issuer,
            @Value("${jwt.audience:provia-api}") String audience
    ) {

        if (jwtSecret == null || jwtSecret.isBlank()) {
            throw new IllegalArgumentException(
                    "JWT secret must not be empty."
            );
        }

        byte[] configuredSecret =
                jwtSecret.getBytes(StandardCharsets.UTF_8);

        if (configuredSecret.length < 32) {
            throw new IllegalArgumentException(
                    "JWT secret must contain at least 32 UTF-8 bytes."
            );
        }

        if (issuer == null || issuer.isBlank()) {
            throw new IllegalArgumentException(
                    "JWT issuer must not be empty."
            );
        }

        if (audience == null || audience.isBlank()) {
            throw new IllegalArgumentException(
                    "JWT audience must not be empty."
            );
        }

        this.secretBytes = configuredSecret;
        this.issuer = issuer;
        this.audience = audience;
    }

    /**
     * Compatibility method.
     * Protected API endpoints accept access tokens only.
     */
    public boolean validateToken(String token) {
        return validateAccessToken(token);
    }

    /**
     * Validates an Auth Service access token.
     *
     * Supported authorization claims:
     *
     * New format:
     * "roles": ["USER", "PROVIDER"]
     *
     * Legacy format:
     * "role": "USER"
     */
    public boolean validateAccessToken(String token) {

        if (token == null
                || token.isBlank()
                || token.length() > MAX_TOKEN_LENGTH) {
            return false;
        }

        try {
            SignedJWT signedJWT = SignedJWT.parse(token);

            if (!JWSAlgorithm.HS256.equals(
                    signedJWT.getHeader().getAlgorithm()
            )) {
                return false;
            }

            JWSVerifier verifier =
                    new MACVerifier(secretBytes);

            if (!signedJWT.verify(verifier)) {
                return false;
            }

            JWTClaimsSet claims =
                    signedJWT.getJWTClaimsSet();

            String subject = claims.getSubject();
            String jwtId = claims.getJWTID();
            String tokenType = claims.getStringClaim("type");
            String email = claims.getStringClaim("email");

            Date issuedAt = claims.getIssueTime();
            Date expiration = claims.getExpirationTime();

            // Validate identity claims.
            if (!isCanonicalUuid(subject)
                    || !isCanonicalUuid(jwtId)) {
                return false;
            }

            // Protected APIs accept access tokens only.
            if (!"access".equals(tokenType)) {
                return false;
            }

            // Validate required access-token claims.
            if (email == null || email.isBlank()) {
                return false;
            }

            // Access tokens must contain at least one valid role.
            if (extractRoles(claims).isEmpty()) {
                return false;
            }

            // Validate issuer.
            if (!issuer.equals(claims.getIssuer())) {
                return false;
            }

            // Validate audience.
            if (claims.getAudience() == null
                    || !claims.getAudience().contains(audience)) {
                return false;
            }

            // Validate timestamps.
            if (issuedAt == null || expiration == null) {
                return false;
            }

            long now = System.currentTimeMillis();

            if (issuedAt.getTime() > now + CLOCK_SKEW_MILLIS) {
                return false;
            }

            if (!expiration.after(new Date(now))) {
                return false;
            }

            if (!expiration.after(issuedAt)) {
                return false;
            }

            return true;

        } catch (ParseException | JOSEException | RuntimeException exception) {
            return false;
        }
    }

    /**
     * Extracts all roles from the JWT.
     *
     * Supports:
     * - roles array: ["USER", "PROVIDER"]
     * - roles string: "USER"
     * - legacy role string: "USER"
     */
    private Set<String> extractRoles(
            JWTClaimsSet claims
    ) throws ParseException {

        Set<String> roles = new LinkedHashSet<>();

        Object rolesClaim = claims.getClaim("roles");

        if (rolesClaim instanceof Collection<?> roleValues) {

            for (Object value : roleValues) {

                if (!(value instanceof String roleName)
                        || !isValidRole(roleName)) {

                    throw new IllegalArgumentException(
                            "Invalid role in JWT roles claim."
                    );
                }

                roles.add(roleName);
            }

        } else if (rolesClaim instanceof String roleName) {

            if (!isValidRole(roleName)) {
                throw new IllegalArgumentException(
                        "Invalid JWT role."
                );
            }

            roles.add(roleName);

        } else if (rolesClaim != null) {

            throw new IllegalArgumentException(
                    "Unsupported JWT roles claim format."
            );
        }

        // Backward compatibility with old single-role tokens.
        if (roles.isEmpty()) {

            String legacyRole = claims.getStringClaim("role");

            if (legacyRole != null) {

                if (!isValidRole(legacyRole)) {
                    throw new IllegalArgumentException(
                            "Invalid legacy JWT role."
                    );
                }

                roles.add(legacyRole);
            }
        }

        return roles;
    }

    private boolean isValidRole(String role) {

        return role != null
                && ROLE_PATTERN.matcher(role).matches();
    }

    private boolean isCanonicalUuid(String value) {

        if (value == null || value.isBlank()) {
            return false;
        }

        try {
            UUID parsed = UUID.fromString(value);

            return parsed.toString().equalsIgnoreCase(value);

        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    public String getUserIdFromToken(String token) {

        try {
            return SignedJWT.parse(token)
                    .getJWTClaimsSet()
                    .getSubject();

        } catch (ParseException exception) {
            throw new IllegalArgumentException(
                    "Invalid JWT token.",
                    exception
            );
        }
    }

    /**
     * Returns all authorization roles from the access token.
     */
    public Set<String> getRolesFromToken(String token) {

        try {
            return extractRoles(
                    SignedJWT.parse(token).getJWTClaimsSet()
            );

        } catch (ParseException | RuntimeException exception) {
            throw new IllegalArgumentException(
                    "Unable to extract JWT roles.",
                    exception
            );
        }
    }

    /**
     * Legacy compatibility accessor.
     *
     * New authorization code should use getRolesFromToken().
     */
    @Deprecated
    public String getRoleFromToken(String token) {

        return getRolesFromToken(token)
                .stream()
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Role claim missing in token."
                ));
    }
}
