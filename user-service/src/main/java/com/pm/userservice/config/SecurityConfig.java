package com.pm.userservice.config;

import com.pm.userservice.security.InternalServiceAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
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
import java.util.List;
import java.util.Set;

@Configuration
public class SecurityConfig {

    private final InternalServiceAuthenticationFilter
            internalServiceAuthenticationFilter;

    public SecurityConfig(
            InternalServiceAuthenticationFilter
                    internalServiceAuthenticationFilter
    ) {
        this.internalServiceAuthenticationFilter =
                internalServiceAuthenticationFilter;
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

                        .requestMatchers("/internal/**")
                        .hasRole("INTERNAL_SERVICE")

                        .requestMatchers("/api/v1/users/**")
                        .authenticated()

                        .anyRequest()
                        .permitAll()
                )

                .addFilterBefore(
                        internalServiceAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class
                )

                .oauth2ResourceServer(oauth2 ->
                        oauth2.jwt(jwt ->
                                jwt.jwtAuthenticationConverter(
                                        jwtAuthenticationConverter
                                )
                        )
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

            // Compatibility with tokens issued before multi-role support.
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