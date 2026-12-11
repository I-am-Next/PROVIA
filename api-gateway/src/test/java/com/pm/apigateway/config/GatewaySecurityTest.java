package com.pm.apigateway.config;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webflux.test.autoconfigure.WebFluxTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.security.config.annotation.method.configuration.EnableReactiveMethodSecurity;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.UUID;

@WebFluxTest
@Import({
        SecurityConfig.class,
        JwtDecoderConfig.class,
        GatewaySecurityTest.SecurityTestController.class,
        GatewaySecurityTest.TestSecurityConfiguration.class
})
@TestPropertySource(properties = {
        "jwt.secret=provia-gateway-test-secret-key-123456789",
        "jwt.issuer=provia-auth",
        "jwt.audience=provia-api"
})
class GatewaySecurityTest {

    private static final String ADMIN_ENDPOINT =
            "/api/v1/catalog/admin/security-test";

    private static final String USER_ENDPOINT =
            "/api/v1/security-test/user";

    private static final String PROVIDER_ENDPOINT =
            "/api/v1/security-test/provider";

    private static final String PUBLIC_PROVIDER_ENDPOINT =
            "/api/v1/providers/profile/public";

    private static final String TEST_SECRET =
            "provia-gateway-test-secret-key-123456789";

    private static final String ISSUER = "provia-auth";

    private static final String AUDIENCE = "provia-api";

    private static final long TOKEN_VALIDITY_MILLIS = 300_000L;

    @Autowired
    private WebTestClient webTestClient;

    // ---------------------------------------------------------
    // Authentication: missing and malformed tokens
    // ---------------------------------------------------------

    @Test
    void protectedEndpointShouldRejectMissingToken() {

        webTestClient.get()
                .uri(ADMIN_ENDPOINT)
                .exchange()
                .expectStatus()
                .isUnauthorized();
    }

    @Test
    void protectedEndpointShouldRejectMalformedToken() {

        webTestClient.get()
                .uri(ADMIN_ENDPOINT)
                .header(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer this-is-not-a-valid-jwt"
                )
                .exchange()
                .expectStatus()
                .isUnauthorized();
    }

    // ---------------------------------------------------------
    // Multi-role JWT support
    // ---------------------------------------------------------

    @Test
    void userRoleShouldBeRecognised() throws JOSEException {

        String token = generateRolesToken(List.of("USER"));

        webTestClient.get()
                .uri(USER_ENDPOINT)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody(String.class)
                .isEqualTo("user-access-granted");
    }

    @Test
    void providerRoleShouldBeRecognised() throws JOSEException {

        String token = generateRolesToken(List.of("PROVIDER"));

        webTestClient.get()
                .uri(PROVIDER_ENDPOINT)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody(String.class)
                .isEqualTo("provider-access-granted");
    }

    @Test
    void userAndProviderRolesShouldBothBeRecognised()
            throws JOSEException {

        String token = generateRolesToken(
                List.of("USER", "PROVIDER")
        );

        webTestClient.get()
                .uri(USER_ENDPOINT)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody(String.class)
                .isEqualTo("user-access-granted");

        webTestClient.get()
                .uri(PROVIDER_ENDPOINT)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody(String.class)
                .isEqualTo("provider-access-granted");
    }

    @Test
    void userAndAdminRolesShouldAllowAdminAccess()
            throws JOSEException {

        String token = generateRolesToken(
                List.of("USER", "ADMIN")
        );

        webTestClient.get()
                .uri(ADMIN_ENDPOINT)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody(String.class)
                .isEqualTo("admin-access-granted");
    }

    @Test
    void ordinaryUserShouldNotAccessAdminEndpoint()
            throws JOSEException {

        String token = generateRolesToken(List.of("USER"));

        webTestClient.get()
                .uri(ADMIN_ENDPOINT)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .exchange()
                .expectStatus()
                .isForbidden();
    }
      //-----------------------------------------------
     // GOOGLE
    //---------------------------------------------------

    @Test
    void googleLoginShouldAllowUnauthenticatedAccess() {

        webTestClient.post()
                .uri("/api/v1/auth/google")
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody(String.class)
                .isEqualTo("google-login-public");
    }



    // ---------------------------------------------------------
    // Backward compatibility: legacy single-role JWT
    // ---------------------------------------------------------

    @Test
    void legacyAdminTokenShouldRemainSupported()
            throws JOSEException {

        String token = generateLegacyToken("ADMIN");

        webTestClient.get()
                .uri(ADMIN_ENDPOINT)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .exchange()
                .expectStatus()
                .isOk();
    }

    @Test
    void legacyUserTokenShouldRemainSupported()
            throws JOSEException {

        String token = generateLegacyToken("USER");

        webTestClient.get()
                .uri(USER_ENDPOINT)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .exchange()
                .expectStatus()
                .isOk();
    }

    // ---------------------------------------------------------
    // Invalid role claims
    // ---------------------------------------------------------

    @Test
    void tokenWithoutRolesShouldBeRejected()
            throws JOSEException {

        String token = generateTokenWithoutRoles();

        webTestClient.get()
                .uri(USER_ENDPOINT)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .exchange()
                .expectStatus()
                .isUnauthorized();
    }

    @Test
    void tokenWithEmptyRolesShouldBeRejected()
            throws JOSEException {

        String token = generateRolesToken(List.of());

        webTestClient.get()
                .uri(USER_ENDPOINT)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .exchange()
                .expectStatus()
                .isUnauthorized();
    }

    @Test
    void tokenWithUnknownRoleShouldBeRejected()
            throws JOSEException {

        String token = generateRolesToken(List.of("SUPERUSER"));

        webTestClient.get()
                .uri(USER_ENDPOINT)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .exchange()
                .expectStatus()
                .isUnauthorized();
    }

    @Test
    void tokenWithMalformedRolesClaimShouldBeRejected()
            throws JOSEException {

        String token = generateMalformedRolesToken();

        webTestClient.get()
                .uri(USER_ENDPOINT)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .exchange()
                .expectStatus()
                .isUnauthorized();
    }

    // ---------------------------------------------------------
    // JWT security validation
    // ---------------------------------------------------------

    @Test
    void refreshTokenShouldBeRejected()
            throws JOSEException {

        String token = generateRolesToken(
                List.of("ADMIN"),
                "refresh",
                ISSUER,
                AUDIENCE,
                futureExpiration(),
                TEST_SECRET
        );

        webTestClient.get()
                .uri(ADMIN_ENDPOINT)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .exchange()
                .expectStatus()
                .isUnauthorized();
    }

    @Test
    void expiredTokenShouldBeRejected()
            throws JOSEException {

        String token = generateRolesToken(
                List.of("USER"),
                "access",
                ISSUER,
                AUDIENCE,
                new Date(System.currentTimeMillis() - 60_000L),
                TEST_SECRET
        );

        webTestClient.get()
                .uri(USER_ENDPOINT)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .exchange()
                .expectStatus()
                .isUnauthorized();
    }

    @Test
    void invalidSignatureShouldBeRejected()
            throws JOSEException {

        String token = generateRolesToken(
                List.of("ADMIN"),
                "access",
                ISSUER,
                AUDIENCE,
                futureExpiration(),
                "different-test-secret-key-123456789"
        );

        webTestClient.get()
                .uri(ADMIN_ENDPOINT)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .exchange()
                .expectStatus()
                .isUnauthorized();
    }

    @Test
    void wrongIssuerShouldBeRejected()
            throws JOSEException {

        String token = generateRolesToken(
                List.of("ADMIN"),
                "access",
                "another-auth-service",
                AUDIENCE,
                futureExpiration(),
                TEST_SECRET
        );

        webTestClient.get()
                .uri(ADMIN_ENDPOINT)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .exchange()
                .expectStatus()
                .isUnauthorized();
    }

    @Test
    void wrongAudienceShouldBeRejected()
            throws JOSEException {

        String token = generateRolesToken(
                List.of("ADMIN"),
                "access",
                ISSUER,
                "another-api",
                futureExpiration(),
                TEST_SECRET
        );

        webTestClient.get()
                .uri(ADMIN_ENDPOINT)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .exchange()
                .expectStatus()
                .isUnauthorized();
    }

    // ---------------------------------------------------------
    // Public provider endpoints
    // ---------------------------------------------------------

    @Test
    void publicProviderListingShouldAllowUnauthenticatedAccess() {

        webTestClient.get()
                .uri(PUBLIC_PROVIDER_ENDPOINT)
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody(String.class)
                .isEqualTo("public-provider-list");
    }

    @Test
    void publicProviderDetailsShouldAllowUnauthenticatedAccess() {

        UUID providerId = UUID.randomUUID();

        webTestClient.get()
                .uri(PUBLIC_PROVIDER_ENDPOINT + "/" + providerId)
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody(String.class)
                .isEqualTo("public-provider-details");
    }

    @Test
    void publicProviderServicesShouldAllowUnauthenticatedAccess() {

        UUID providerId = UUID.randomUUID();

        webTestClient.get()
                .uri("/api/v1/providers/" + providerId + "/services")
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody(String.class)
                .isEqualTo("public-provider-services");
    }

    // ---------------------------------------------------------
    // Protected provider operations
    // ---------------------------------------------------------

    @Test
    void providerRegistrationShouldRequireAuthentication() {

        webTestClient.post()
                .uri("/api/v1/providers/profile")
                .exchange()
                .expectStatus()
                .isUnauthorized();
    }

    @Test
    void providerIdentityUpdateShouldRequireAuthentication() {

        webTestClient.patch()
                .uri("/api/v1/providers/profile/identity")
                .exchange()
                .expectStatus()
                .isUnauthorized();
    }

    // ---------------------------------------------------------
    // JWT generation helpers
    // ---------------------------------------------------------

    private String generateRolesToken(
            List<String> roles
    ) throws JOSEException {

        return generateRolesToken(
                roles,
                "access",
                ISSUER,
                AUDIENCE,
                futureExpiration(),
                TEST_SECRET
        );
    }

    private String generateRolesToken(
            List<String> roles,
            String type,
            String issuer,
            String audience,
            Date expiration,
            String signingSecret
    ) throws JOSEException {

        Date now = new Date();

        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject(UUID.randomUUID().toString())
                .jwtID(UUID.randomUUID().toString())
                .issuer(issuer)
                .audience(audience)
                .issueTime(now)
                .expirationTime(expiration)
                .claim("type", type)
                .claim("roles", roles)
                .build();

        return sign(claims, signingSecret);
    }

    private String generateLegacyToken(
            String role
    ) throws JOSEException {

        Date now = new Date();

        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject(UUID.randomUUID().toString())
                .jwtID(UUID.randomUUID().toString())
                .issuer(ISSUER)
                .audience(AUDIENCE)
                .issueTime(now)
                .expirationTime(futureExpiration())
                .claim("type", "access")
                .claim("role", role)
                .build();

        return sign(claims, TEST_SECRET);
    }

    private String generateTokenWithoutRoles()
            throws JOSEException {

        Date now = new Date();

        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject(UUID.randomUUID().toString())
                .jwtID(UUID.randomUUID().toString())
                .issuer(ISSUER)
                .audience(AUDIENCE)
                .issueTime(now)
                .expirationTime(futureExpiration())
                .claim("type", "access")
                .build();

        return sign(claims, TEST_SECRET);
    }

    private String generateMalformedRolesToken()
            throws JOSEException {

        Date now = new Date();

        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject(UUID.randomUUID().toString())
                .jwtID(UUID.randomUUID().toString())
                .issuer(ISSUER)
                .audience(AUDIENCE)
                .issueTime(now)
                .expirationTime(futureExpiration())
                .claim("type", "access")
                .claim("roles", "USER,PROVIDER")
                .build();

        return sign(claims, TEST_SECRET);
    }

    private String sign(
            JWTClaimsSet claims,
            String signingSecret
    ) throws JOSEException {

        SignedJWT jwt = new SignedJWT(
                new JWSHeader(JWSAlgorithm.HS256),
                claims
        );

        jwt.sign(new MACSigner(
                signingSecret.getBytes(StandardCharsets.UTF_8)
        ));

        return jwt.serialize();
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }

    private Date futureExpiration() {
        return new Date(
                System.currentTimeMillis() + TOKEN_VALIDITY_MILLIS
        );
    }

    // ---------------------------------------------------------
    // Test-only security configuration
    // ---------------------------------------------------------

    @TestConfiguration(proxyBeanMethods = false)
    @EnableReactiveMethodSecurity
    static class TestSecurityConfiguration {

        @Bean
        ObjectMapper objectMapper() {
            return new ObjectMapper().findAndRegisterModules();
        }
    }

    // ---------------------------------------------------------
    // Test-only HTTP endpoints
    // ---------------------------------------------------------

    @RestController
    public static class SecurityTestController {

        @GetMapping("/api/v1/catalog/admin/security-test")
        public String adminEndpoint() {
            return "admin-access-granted";
        }

        @GetMapping("/api/v1/security-test/user")
        @org.springframework.security.access.prepost.PreAuthorize(
                "hasRole('USER')"
        )
        public Mono<String> userEndpoint() {
            return Mono.just("user-access-granted");
        }

        @GetMapping("/api/v1/security-test/both")
        public Mono<String> bothRolesEndpoint() {
            return Mono.just("both");
        }

        @GetMapping("/api/v1/security-test/provider")
        @org.springframework.security.access.prepost.PreAuthorize(
                "hasRole('PROVIDER')"
        )
        public Mono<String> providerEndpoint() {
            return Mono.just("provider-access-granted");
        }

        @GetMapping("/api/v1/providers/profile/public")
        public String publicProviderListing() {
            return "public-provider-list";
        }

        @GetMapping("/api/v1/providers/profile/public/{providerId}")
        public String publicProviderDetails(
                @PathVariable UUID providerId
        ) {
            return "public-provider-details";
        }

        @GetMapping("/api/v1/providers/{providerId}/services")
        public String publicProviderServices(
                @PathVariable UUID providerId
        ) {
            return "public-provider-services";
        }

        @PostMapping("/api/v1/providers/profile")
        public String createProviderProfile() {
            return "provider-created";
        }

        @PostMapping("/api/v1/auth/google")
        public String googleLogin() {
            return "google-login-public";
        }

        @PatchMapping("/api/v1/providers/profile/identity")
        public String updateProviderIdentity() {
            return "provider-identity-updated";
        }
    }
}
