package com.pm.paymentservicenew.security;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSVerifier;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.SignedJWT;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.util.Collection;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
public class JwtUtil {

    private static final Set<String> ALLOWED_ROLES =
            Set.of("USER", "PROVIDER", "ADMIN");

    private final byte[] secretBytes;

    public JwtUtil(
            @Value("${jwt.secret}") String jwtSecret
    ) {
        if (jwtSecret == null
                || jwtSecret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException(
                    "JWT secret must contain at least 32 UTF-8 bytes."
            );
        }

        this.secretBytes = jwtSecret.getBytes(StandardCharsets.UTF_8);
    }

    public boolean validateToken(String token) {
        try {
            SignedJWT signedJWT = SignedJWT.parse(token);

            if (!"HS256".equals(signedJWT.getHeader().getAlgorithm().getName())) {
                return false;
            }

            JWSVerifier verifier = new MACVerifier(secretBytes);

            if (!signedJWT.verify(verifier)) {
                return false;
            }

            var claims = signedJWT.getJWTClaimsSet();

            Date expiration = claims.getExpirationTime();

            if (expiration == null || !expiration.after(new Date())) {
                return false;
            }

            Date notBefore = claims.getNotBeforeTime();

            if (notBefore != null && notBefore.after(new Date())) {
                return false;
            }

            if (!"access".equals(claims.getStringClaim("type"))) {
                return false;
            }

            if (!isValidUuid(claims.getSubject())) {
                return false;
            }

            return !extractRoles(signedJWT).isEmpty();

        } catch (ParseException | JOSEException | RuntimeException exception) {
            return false;
        }
    }

    public Authentication getAuthentication(String token) {
        AuthenticatedUser user = getAuthenticatedUser(token);

        List<SimpleGrantedAuthority> authorities = user.roles()
                .stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                .toList();

        return new UsernamePasswordAuthenticationToken(
                user,
                null,
                authorities
        );
    }

    public AuthenticatedUser getAuthenticatedUser(String token) {
        try {
            SignedJWT jwt = SignedJWT.parse(token);
            var claims = jwt.getJWTClaimsSet();

            if (!"access".equals(claims.getStringClaim("type"))) {
                throw new IllegalArgumentException(
                        "Refresh token cannot authenticate requests."
                );
            }

            UUID userId = UUID.fromString(claims.getSubject());

            String email = claims.getStringClaim("email");

            Set<String> roles = extractRoles(jwt);

            if (roles.isEmpty()) {
                throw new IllegalArgumentException(
                        "JWT role claim is missing or invalid."
                );
            }

            return new AuthenticatedUser(userId, email, roles);

        } catch (Exception exception) {
            throw new IllegalArgumentException(
                    "Invalid JWT token.",
                    exception
            );
        }
    }

    private Set<String> extractRoles(SignedJWT jwt)
            throws ParseException {

        var claims = jwt.getJWTClaimsSet();

        Object rolesClaim = claims.getClaim("roles");

        Set<String> roles = new LinkedHashSet<>();

        if (rolesClaim instanceof Collection<?> roleCollection) {
            for (Object value : roleCollection) {
                if (!(value instanceof String role)) {
                    return Set.of();
                }

                if (!ALLOWED_ROLES.contains(role)) {
                    return Set.of();
                }

                roles.add(role);
            }

        } else if (rolesClaim instanceof String role) {
            // Defensive compatibility for a string-form roles claim.
            if (!ALLOWED_ROLES.contains(role)) {
                return Set.of();
            }

            roles.add(role);
        }

        // Legacy single-role token support.
        if (roles.isEmpty()) {
            String legacyRole = claims.getStringClaim("role");

            if (legacyRole != null && !legacyRole.isBlank()) {
                if (!ALLOWED_ROLES.contains(legacyRole)) {
                    return Set.of();
                }

                roles.add(legacyRole);
            }
        }

        return roles;
    }

    private boolean isValidUuid(String value) {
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
}
