package com.pm.authservice.util;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.JWSSigner;
import com.nimbusds.jose.JWSVerifier;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.pm.authservice.config.JwtConfig;
import com.pm.authservice.model.Role;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.util.Collection;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Component
public class JwtUtil {

    private static final long CLOCK_SKEW_MILLIS = 60_000L;

    private static final String ACCESS_TOKEN = "access";
    private static final String REFRESH_TOKEN = "refresh";

    private static final String TOKEN_VERSION_CLAIM = "tokenVersion";

    private final byte[] secretBytes;
    private final long refreshTokenExpirationMillis;
    private final String issuer;
    private final String audience;

    public JwtUtil(JwtConfig jwtConfig) {
        this.secretBytes = jwtConfig.getSecret()
                .getBytes(StandardCharsets.UTF_8);

        this.refreshTokenExpirationMillis =
                jwtConfig.getRefreshTokenExpirationMillis();

        this.issuer = jwtConfig.getIssuer();
        this.audience = jwtConfig.getAudience();
    }

    /**
     * Generates an access token containing multiple roles
     * and the current account token version.
     */
    public String generateAccessToken(
            String userId,
            String email,
            Collection<Role> roles,
            long tokenVersion
    ) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException(
                    "Access token requires an email."
            );
        }

        if (roles == null || roles.isEmpty()) {
            throw new IllegalArgumentException(
                    "Access token requires at least one role."
            );
        }

        if (tokenVersion < 0) {
            throw new IllegalArgumentException(
                    "Token version cannot be negative."
            );
        }

        List<String> roleNames = roles.stream()
                .map(role -> {
                    if (role == null) {
                        throw new IllegalArgumentException(
                                "Access token contains a null role."
                        );
                    }

                    return role.name();
                })
                .distinct()
                .toList();

        return generateToken(
                userId,
                email,
                roleNames,
                tokenVersion,
                JwtConfig.ACCESS_TOKEN_EXPIRATION,
                ACCESS_TOKEN
        );
    }

    /**
     * Compatibility overload for existing callers.
     * New authentication flows should pass the persisted token version.
     */
    @Deprecated
    public String generateAccessToken(
            String userId,
            String email,
            Collection<Role> roles
    ) {
        return generateAccessToken(
                userId,
                email,
                roles,
                0L
        );
    }

    /**
     * Compatibility overload for existing single-role callers.
     */
    @Deprecated
    public String generateAccessToken(
            String userId,
            String email,
            Role role
    ) {
        return generateAccessToken(
                userId,
                email,
                List.of(role),
                0L
        );
    }

    /**
     * Generates a refresh token without authorization claims.
     */
    public String generateRefreshToken(String userId) {
        return generateToken(
                userId,
                null,
                null,
                null,
                refreshTokenExpirationMillis,
                REFRESH_TOKEN
        );
    }

    private String generateToken(
            String userId,
            String email,
            List<String> roles,
            Long tokenVersion,
            long expiration,
            String type
    ) {
        if (!isValidUuid(userId)) {
            throw new IllegalArgumentException(
                    "JWT subject must be a valid canonical user UUID."
            );
        }

        if (expiration <= 0) {
            throw new IllegalArgumentException(
                    "JWT expiration must be greater than zero."
            );
        }

        try {
            long issuedAt = System.currentTimeMillis();

            long expiresAt = Math.addExact(
                    issuedAt,
                    expiration
            );

            JWTClaimsSet.Builder claimsBuilder =
                    new JWTClaimsSet.Builder()
                            .issuer(issuer)
                            .audience(audience)
                            .subject(userId)
                            .jwtID(UUID.randomUUID().toString())
                            .issueTime(new Date(issuedAt))
                            .expirationTime(new Date(expiresAt))
                            .claim("type", type);

            if (email != null) {
                claimsBuilder.claim("email", email);
            }

            if (roles != null && !roles.isEmpty()) {
                claimsBuilder.claim("roles", roles);
            }

            if (tokenVersion != null) {
                claimsBuilder.claim(
                        TOKEN_VERSION_CLAIM,
                        tokenVersion
                );
            }

            SignedJWT signedJWT = new SignedJWT(
                    new JWSHeader(JWSAlgorithm.HS256),
                    claimsBuilder.build()
            );

            JWSSigner signer = new MACSigner(secretBytes);
            signedJWT.sign(signer);

            return signedJWT.serialize();

        } catch (JOSEException | ArithmeticException exception) {
            throw new IllegalStateException(
                    "Error generating JWT token.",
                    exception
            );
        }
    }

    public boolean validateToken(String token) {
        return validate(token, null);
    }

    public boolean validateAccessToken(String token) {
        return validate(token, ACCESS_TOKEN);
    }

    public boolean validateRefreshToken(String token) {
        return validate(token, REFRESH_TOKEN);
    }

    private boolean validate(
            String token,
            String expectedType
    ) {
        if (token == null || token.isBlank()) {
            return false;
        }

        try {
            SignedJWT signedJWT = SignedJWT.parse(token);

            if (!JWSAlgorithm.HS256.equals(
                    signedJWT.getHeader().getAlgorithm()
            )) {
                return false;
            }

            JWSVerifier verifier = new MACVerifier(secretBytes);

            if (!signedJWT.verify(verifier)) {
                return false;
            }

            JWTClaimsSet claims = signedJWT.getJWTClaimsSet();

            String subject = claims.getSubject();
            String jwtId = claims.getJWTID();
            String tokenType = claims.getStringClaim("type");

            Date issuedAt = claims.getIssueTime();
            Date expiration = claims.getExpirationTime();

            if (!isValidUuid(subject) || !isValidUuid(jwtId)) {
                return false;
            }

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

            if (!issuer.equals(claims.getIssuer())) {
                return false;
            }

            if (claims.getAudience() == null
                    || !claims.getAudience().contains(audience)) {
                return false;
            }

            if (!ACCESS_TOKEN.equals(tokenType)
                    && !REFRESH_TOKEN.equals(tokenType)) {
                return false;
            }

            if (expectedType != null
                    && !expectedType.equals(tokenType)) {
                return false;
            }

            if (ACCESS_TOKEN.equals(tokenType)) {
                String email = claims.getStringClaim("email");
                Long tokenVersion =
                        claims.getLongClaim(TOKEN_VERSION_CLAIM);

                if (email == null || email.isBlank()) {
                    return false;
                }

                if (tokenVersion == null || tokenVersion < 0) {
                    return false;
                }

                if (extractRoles(claims).isEmpty()) {
                    return false;
                }
            }

            if (REFRESH_TOKEN.equals(tokenType)) {
                if (claims.getClaim("roles") != null
                        || claims.getClaim("role") != null
                        || claims.getClaim("email") != null
                        || claims.getClaim(TOKEN_VERSION_CLAIM) != null) {
                    return false;
                }
            }

            return true;

        } catch (ParseException | JOSEException | RuntimeException exception) {
            return false;
        }
    }

    private Set<Role> extractRoles(
            JWTClaimsSet claims
    ) throws ParseException {

        Set<Role> roles = new LinkedHashSet<>();

        Object rolesClaim = claims.getClaim("roles");

        if (rolesClaim instanceof Collection<?> values) {

            for (Object value : values) {

                if (!(value instanceof String roleName)
                        || roleName.isBlank()) {
                    throw new IllegalArgumentException(
                            "Invalid role in JWT roles claim."
                    );
                }

                roles.add(Role.valueOf(roleName));
            }

        } else if (rolesClaim instanceof String roleName
                && !roleName.isBlank()) {

            roles.add(Role.valueOf(roleName));
        }

        // Compatibility with previously issued single-role tokens.
        if (roles.isEmpty()) {

            String legacyRole = claims.getStringClaim("role");

            if (legacyRole != null && !legacyRole.isBlank()) {
                roles.add(Role.valueOf(legacyRole));
            }
        }

        return roles;
    }

    private boolean isValidUuid(String value) {

        if (value == null || value.isBlank()) {
            return false;
        }

        try {
            UUID parsedUuid = UUID.fromString(value);

            return parsedUuid.toString()
                    .equalsIgnoreCase(value);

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

    public Set<Role> getRolesFromToken(String token) {

        try {
            return extractRoles(
                    SignedJWT.parse(token).getJWTClaimsSet()
            );

        } catch (ParseException exception) {
            throw new IllegalArgumentException(
                    "Invalid JWT token.",
                    exception
            );
        }
    }

    public long getTokenVersionFromToken(String token) {

        try {
            Long tokenVersion = SignedJWT.parse(token)
                    .getJWTClaimsSet()
                    .getLongClaim(TOKEN_VERSION_CLAIM);

            if (tokenVersion == null || tokenVersion < 0) {
                throw new IllegalArgumentException(
                        "Token version claim is missing or invalid."
                );
            }

            return tokenVersion;

        } catch (ParseException exception) {
            throw new IllegalArgumentException(
                    "Invalid JWT token.",
                    exception
            );
        }
    }

    /**
     * Temporary compatibility accessor.
     * New authorization code should use getRolesFromToken().
     */
    @Deprecated
    public Role getRoleFromToken(String token) {

        return getRolesFromToken(token)
                .stream()
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Role claim missing in token."
                ));
    }

    public String getTokenType(String token) {

        try {
            return SignedJWT.parse(token)
                    .getJWTClaimsSet()
                    .getStringClaim("type");

        } catch (ParseException exception) {
            throw new IllegalArgumentException(
                    "Invalid JWT token.",
                    exception
            );
        }
    }

    public long getRefreshTokenExpirationMillis() {
        return refreshTokenExpirationMillis;
    }
}
