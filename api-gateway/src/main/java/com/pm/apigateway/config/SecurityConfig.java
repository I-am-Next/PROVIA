package com.pm.apigateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverterAdapter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import reactor.core.publisher.Mono;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

import static org.springframework.security.config.Customizer.withDefaults;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    private static final Set<String> ALLOWED_ROLES =
            Set.of("USER", "PROVIDER", "ADMIN");

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(
            ServerHttpSecurity http,
            Converter<Jwt, Mono<AbstractAuthenticationToken>>
                    jwtAuthenticationConverter
    ) {

        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)

                .cors(withDefaults())

                .authorizeExchange(exchange -> exchange

                        .pathMatchers(HttpMethod.OPTIONS, "/**")
                        .permitAll()

                        // Public authentication and account recovery endpoints.
                        .pathMatchers(
                                HttpMethod.POST,
                                "/api/v1/auth/register",
                                "/api/v1/auth/login",
                                "/api/v1/auth/refresh",
                                "/api/v1/auth/google",
                                "/api/v1/auth/logout",
                                "/api/v1/auth/verify-email",
                                "/api/v1/auth/resend-verification",
                                "/api/v1/auth/password-reset/request",
                                "/api/v1/auth/password-reset/complete"
                        )
                        .permitAll()

                        // All other Auth Service endpoints require a JWT.
                        .pathMatchers("/api/v1/auth/**")
                        .authenticated()

                        .pathMatchers(
                                HttpMethod.GET,
                                "/api/v1/providers/profile/public",
                                "/api/v1/providers/profile/public/**"
                        )
                        .permitAll()

                        .pathMatchers(
                                HttpMethod.GET,
                                "/api/v1/providers/*/services"
                        )
                        .permitAll()

                        .pathMatchers(
                                HttpMethod.GET,
                                "/api/v1/ratings/providers/*/summary",
                                "/api/v1/ratings/providers/*/reviews"
                        )
                        .permitAll()

                        .pathMatchers(
                                HttpMethod.GET,
                                "/api/v1/media/*/content"
                        )
                        .permitAll()

                        .pathMatchers(
                                HttpMethod.GET,
                                "/api/v1/media/public/owners/*/portfolio"
                        )
                        .permitAll()

                        .pathMatchers("/api/v1/catalog/admin/**")
                        .hasRole("ADMIN")

                        .pathMatchers("/api/v1/catalog/**")
                        .permitAll()

                        .pathMatchers("/api/internal/**")
                        .denyAll()

                        .anyExchange()
                        .authenticated()
                )

                .oauth2ResourceServer(oauth ->
                        oauth.jwt(jwt ->
                                jwt.jwtAuthenticationConverter(
                                        jwtAuthenticationConverter
                                )
                        )
                )

                .build();
    }

    @Bean
    public Converter<Jwt, Mono<AbstractAuthenticationToken>>
    jwtAuthenticationConverter() {

        JwtAuthenticationConverter converter =
                new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(
                this::convertAuthorities
        );

        return new ReactiveJwtAuthenticationConverterAdapter(converter);
    }

    private Collection<GrantedAuthority> convertAuthorities(Jwt jwt) {
        Set<String> roles = extractRoles(jwt);

        return roles.stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                .map(GrantedAuthority.class::cast)
                .toList();
    }

    private Set<String> extractRoles(Jwt jwt) {
        Set<String> roles = new LinkedHashSet<>();

        Object rolesClaim = jwt.getClaims().get("roles");

        if (rolesClaim instanceof Collection<?> values) {
            for (Object value : values) {
                if (!(value instanceof String role)
                        || !ALLOWED_ROLES.contains(role)) {
                    throw new IllegalArgumentException(
                            "JWT contains an invalid or unsupported role."
                    );
                }

                roles.add(role);
            }

        } else if (rolesClaim != null) {
            throw new IllegalArgumentException(
                    "JWT roles claim must be an array."
            );

        } else {
            String legacyRole = jwt.getClaimAsString("role");

            if (legacyRole == null
                    || !ALLOWED_ROLES.contains(legacyRole)) {
                throw new IllegalArgumentException(
                        "JWT does not contain a valid role."
                );
            }

            roles.add(legacyRole);
        }

        if (roles.isEmpty()) {
            throw new IllegalArgumentException(
                    "JWT must contain at least one role."
            );
        }

        return roles;
    }
}
