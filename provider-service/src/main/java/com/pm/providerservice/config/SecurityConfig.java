package com.pm.providerservice.config;

import com.pm.providerservice.security.InternalAdminAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private final InternalAdminAuthenticationFilter internalAdminFilter;

    public SecurityConfig(
            InternalAdminAuthenticationFilter internalAdminFilter
    ) {
        this.internalAdminFilter = internalAdminFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationConverter jwtAuthenticationConverter
    ) throws Exception {

        http
                .csrf(AbstractHttpConfigurer::disable)

                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                .authorizeHttpRequests(auth -> auth

                        // Internal endpoints authenticate using the
                        // dedicated service-to-service filter.
                        .requestMatchers("/internal/admin/**")
                        .permitAll()

                        // Public provider profile and credential discovery.
                        .requestMatchers(
                                HttpMethod.GET,
                                "/providers/profile/public",
                                "/providers/profile/public/**"
                        ).permitAll()

                        // Public operating location.
                        .requestMatchers(
                                HttpMethod.GET,
                                "/providers/profile/operating-location/*"
                        ).permitAll()

                        // Provider-owned operations.
                        .requestMatchers("/providers/me/**")
                        .authenticated()

                        // Public provider service listing.
                        .requestMatchers(
                                HttpMethod.GET,
                                "/providers/*/services"
                        ).permitAll()

                        // Public individual provider service.
                        .requestMatchers(
                                HttpMethod.GET,
                                "/providers/services/*"
                        ).permitAll()

                        // Remaining provider endpoints require JWT.
                        .requestMatchers("/providers/**")
                        .authenticated()
                )

                .oauth2ResourceServer(oauth2 ->
                        oauth2.jwt(jwt ->
                                jwt.jwtAuthenticationConverter(
                                        jwtAuthenticationConverter
                                )
                        )
                )

                .addFilterBefore(
                        internalAdminFilter,
                        UsernamePasswordAuthenticationFilter.class
                );

        return http.build();
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {

        JwtAuthenticationConverter converter =
                new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(
                new MultiRoleAuthoritiesConverter()
        );

        return converter;
    }

    private static class MultiRoleAuthoritiesConverter
            implements Converter<Jwt, Collection<GrantedAuthority>> {

        @Override
        public Collection<GrantedAuthority> convert(Jwt jwt) {

            Set<String> roles = new LinkedHashSet<>();

            Object rolesClaim = jwt.getClaims().get("roles");

            if (rolesClaim instanceof Collection<?> values) {
                values.stream()
                        .filter(String.class::isInstance)
                        .map(String.class::cast)
                        .filter(value -> !value.isBlank())
                        .forEach(roles::add);

            } else if (rolesClaim instanceof String role
                    && !role.isBlank()) {
                roles.add(role);
            }

            if (roles.isEmpty()) {
                String legacyRole = jwt.getClaimAsString("role");

                if (legacyRole != null && !legacyRole.isBlank()) {
                    roles.add(legacyRole);
                }
            }

            return roles.stream()
                    .map(role -> new SimpleGrantedAuthority(
                            "ROLE_" + role
                    ))
                    .map(GrantedAuthority.class::cast)
                    .toList();
        }
    }
}