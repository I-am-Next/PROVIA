package com.pm.authservice.config;

import com.pm.authservice.security.JwtAuthenticationFilter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private static final String ADMIN_ACCOUNTS_INTERNAL_PATH =
            "/api/internal/v1/admin-accounts/";

    private static final String TOKEN_INTERNAL_PATH =
            "/api/internal/v1/tokens/";

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final String adminServiceSecret;

    public SecurityConfig(
            JwtAuthenticationFilter jwtAuthenticationFilter,
            @Value("${internal.auth.admin-service-secret:}")
            String adminServiceSecret
    ) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.adminServiceSecret = adminServiceSecret;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http
    ) throws Exception {

        InternalServiceAuthenticationFilter internalServiceFilter =
                new InternalServiceAuthenticationFilter(
                        adminServiceSecret
                );

        http
                .csrf(AbstractHttpConfigurer::disable)

                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )

                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(
                                new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)
                        )
                        .accessDeniedHandler((request, response, exception) ->
                                response.sendError(HttpStatus.FORBIDDEN.value())
                        )
                )

                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/api/v1/auth/register",
                                "/api/v1/auth/login",
                                "/api/v1/auth/refresh",
                                "/api/v1/auth/google",
                                "/api/v1/auth/logout",
                                "/api/v1/auth/verify-email",
                                "/api/v1/auth/resend-verification",
                                "/api/v1/auth/password-reset/request",
                                "/api/v1/auth/password-reset/complete"
                        ).permitAll()

                        .requestMatchers(
                                ADMIN_ACCOUNTS_INTERNAL_PATH + "**",
                                TOKEN_INTERNAL_PATH + "**"
                        ).hasRole("INTERNAL_SERVICE")

                        .requestMatchers(
                                "/api/v1/auth/logout-all"
                        ).authenticated()

                        .anyRequest().authenticated()
                )

                .addFilterBefore(
                        internalServiceFilter,
                        UsernamePasswordAuthenticationFilter.class
                )

                .addFilterBefore(
                        jwtAuthenticationFilter,
                        BasicAuthenticationFilter.class
                );

        return http.build();
    }

    private static final class InternalServiceAuthenticationFilter
            extends OncePerRequestFilter {

        private static final String SECRET_HEADER = "X-Admin-Service-Key";
        private static final String INTERNAL_PRINCIPAL = "admin-service";

        private final byte[] configuredSecret;

        private InternalServiceAuthenticationFilter(String configuredSecret) {
            this.configuredSecret = configuredSecret == null
                    ? new byte[0]
                    : configuredSecret.getBytes(StandardCharsets.UTF_8);
        }

        @Override
        protected boolean shouldNotFilter(HttpServletRequest request) {
            String path = request.getServletPath();

            return !path.startsWith(ADMIN_ACCOUNTS_INTERNAL_PATH)
                    && !path.startsWith(TOKEN_INTERNAL_PATH);
        }

        @Override
        protected void doFilterInternal(
                HttpServletRequest request,
                HttpServletResponse response,
                FilterChain filterChain
        ) throws ServletException, IOException {

            if (configuredSecret.length < 32) {
                response.sendError(
                        HttpStatus.SERVICE_UNAVAILABLE.value(),
                        "Internal service authentication is not configured."
                );
                return;
            }

            String suppliedSecret = request.getHeader(SECRET_HEADER);

            if (suppliedSecret == null || suppliedSecret.isBlank()) {
                reject(response);
                return;
            }

            byte[] suppliedBytes =
                    suppliedSecret.getBytes(StandardCharsets.UTF_8);

            if (!MessageDigest.isEqual(configuredSecret, suppliedBytes)) {
                reject(response);
                return;
            }

            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(
                            INTERNAL_PRINCIPAL,
                            null,
                            List.of(
                                    new SimpleGrantedAuthority(
                                            "ROLE_INTERNAL_SERVICE"
                                    )
                            )
                    );

            SecurityContextHolder.getContext()
                    .setAuthentication(authentication);

            filterChain.doFilter(request, response);
        }

        private void reject(HttpServletResponse response)
                throws IOException {
            SecurityContextHolder.clearContext();

            response.sendError(
                    HttpStatus.UNAUTHORIZED.value(),
                    "Invalid internal service credentials."
            );
        }
    }
}
