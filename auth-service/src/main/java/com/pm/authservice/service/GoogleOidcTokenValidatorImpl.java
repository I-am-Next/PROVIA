package com.pm.authservice.service;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.proc.JWSVerificationKeySelector;
import com.nimbusds.jose.proc.SecurityContext;
import com.nimbusds.jose.util.DefaultResourceRetriever;
import com.nimbusds.jose.jwk.source.RemoteJWKSet;
import com.nimbusds.jwt.proc.DefaultJWTProcessor;
import com.nimbusds.jwt.JWTClaimsSet;
import com.pm.authservice.config.GoogleOidcProperties;
import com.pm.authservice.dto.GoogleIdentityClaims;
import com.pm.authservice.exception.InvalidTokenException;
import org.springframework.stereotype.Service;

import java.net.URL;
import java.text.ParseException;
import java.time.Instant;
import java.util.Date;
import java.util.List;

@Service
public class GoogleOidcTokenValidatorImpl
        implements GoogleOidcTokenValidator {

    private static final String GOOGLE_JWKS_URL =
            "https://www.googleapis.com/oauth2/v3/certs";

    private static final long CLOCK_SKEW_SECONDS = 60L;

    private static final List<String> TRUSTED_ISSUERS = List.of(
            "https://accounts.google.com",
            "accounts.google.com"
    );

    private final GoogleOidcProperties properties;
    private final DefaultJWTProcessor<SecurityContext> jwtProcessor;

    public GoogleOidcTokenValidatorImpl(
            GoogleOidcProperties properties
    ) {
        this.properties = properties;

        try {
            RemoteJWKSet<SecurityContext> keySource =
                    new RemoteJWKSet<>(
                            new URL(GOOGLE_JWKS_URL),
                            new DefaultResourceRetriever(
                                    2_000,
                                    2_000,
                                    50_000
                            )
                    );

            this.jwtProcessor =
                    new DefaultJWTProcessor<>();

            this.jwtProcessor.setJWSKeySelector(
                    new JWSVerificationKeySelector<>(
                            JWSAlgorithm.RS256,
                            keySource
                    )
            );

        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Unable to initialize Google signing-key validation.",
                    exception
            );
        }
    }

    @Override
    public GoogleIdentityClaims validate(String idToken) {

        if (idToken == null || idToken.isBlank()) {
            throw new InvalidTokenException(
                    "Google ID token is required."
            );
        }

        String clientId = properties.clientId();

        if (clientId == null || clientId.isBlank()) {
            throw new IllegalStateException(
                    "Google OIDC client ID is not configured."
            );
        }

        try {
            JWTClaimsSet claims = jwtProcessor.process(
                    idToken,
                    null
            );

            validateIssuer(claims);
            validateAudience(claims, clientId);
            validateExpiration(claims);
            validateIssuedAt(claims);
            validateVerifiedEmail(claims);

            String subject = claims.getSubject();
            String email = claims.getStringClaim("email");
            String fullName = getFullName(claims, subject, email);

            return new GoogleIdentityClaims(
                    subject,
                    email.trim().toLowerCase(),
                    fullName.trim()
            );

        } catch (InvalidTokenException exception) {
            throw exception;

        } catch (Exception exception) {
            throw new InvalidTokenException(
                    "Google ID token is invalid or could not be verified."
            );
        }
    }

    private static String getFullName(JWTClaimsSet claims, String subject, String email) throws ParseException {
        String fullName = claims.getStringClaim("name");

        if (subject == null || subject.isBlank()) {
            throw new InvalidTokenException(
                    "Google identity subject is missing."
            );
        }

        if (email == null || email.isBlank()) {
            throw new InvalidTokenException(
                    "Google account email is missing."
            );
        }

        if (fullName == null || fullName.isBlank()) {
            fullName = email.substring(0, email.indexOf('@'));
        }
        return fullName;
    }

    private void validateIssuer(JWTClaimsSet claims) {

        if (!TRUSTED_ISSUERS.contains(claims.getIssuer())) {
            throw new InvalidTokenException(
                    "Google ID token issuer is invalid."
            );
        }
    }

    private void validateAudience(
            JWTClaimsSet claims,
            String expectedClientId
    ) {
        List<String> audiences = claims.getAudience();

        if (audiences == null || !audiences.contains(expectedClientId)) {
            throw new InvalidTokenException(
                    "Google ID token audience is invalid."
            );
        }

        if (audiences.size() > 1) {
            Object authorizedPartyClaim = claims.getClaim("azp");

            String authorizedParty = authorizedPartyClaim instanceof String
                    ? (String) authorizedPartyClaim
                    : null;

            if (!expectedClientId.equals(authorizedParty)) {
                throw new InvalidTokenException(
                        "Google ID token authorized party is invalid."
                );
            }
        }
    }

    private void validateExpiration(JWTClaimsSet claims) {

        Date expiration = claims.getExpirationTime();

        if (expiration == null) {
            throw new InvalidTokenException(
                    "Google ID token expiration is missing."
            );
        }

        Instant now = Instant.now();

        if (!expiration.toInstant().isAfter(
                now.minusSeconds(CLOCK_SKEW_SECONDS)
        )) {
            throw new InvalidTokenException(
                    "Google ID token has expired."
            );
        }
    }

    private void validateIssuedAt(JWTClaimsSet claims) {

        Date issuedAt = claims.getIssueTime();

        if (issuedAt == null) {
            throw new InvalidTokenException(
                    "Google ID token issued-at time is missing."
            );
        }

        Instant now = Instant.now();

        if (issuedAt.toInstant().isAfter(
                now.plusSeconds(CLOCK_SKEW_SECONDS)
        )) {
            throw new InvalidTokenException(
                    "Google ID token issued-at time is invalid."
            );
        }
    }

    private void validateVerifiedEmail(JWTClaimsSet claims)
            throws Exception {

        Boolean emailVerified =
                claims.getBooleanClaim("email_verified");

        if (!Boolean.TRUE.equals(emailVerified)) {
            throw new InvalidTokenException(
                    "Google account email has not been verified."
            );
        }
    }
}