
package com.pm.apigateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsConfigurationSource;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

@Configuration
public class CorsConfig {

    private final List<String> allowedOrigins;

    public CorsConfig(
            @Value("${app.cors.allowed-origins:http://localhost:3000}")
            String allowedOrigins
    ) {
        this.allowedOrigins = Arrays.stream(
                        allowedOrigins.split(",")
                )
                .map(String::trim)
                .filter(StringUtils::hasText)
                .distinct()
                .toList();

        if (this.allowedOrigins.isEmpty()) {
            throw new IllegalStateException(
                    "At least one CORS allowed origin must be configured"
            );
        }

        if (this.allowedOrigins.contains("*")) {
            throw new IllegalStateException(
                    "Wildcard CORS origins are not allowed when credentials are enabled"
            );
        }
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {

        CorsConfiguration configuration = new CorsConfiguration();

        configuration.setAllowedOrigins(allowedOrigins);

        configuration.setAllowedMethods(
                List.of(
                        "GET",
                        "POST",
                        "PUT",
                        "PATCH",
                        "DELETE",
                        "OPTIONS"
                )
        );

        configuration.setAllowedHeaders(
                List.of(
                        "Authorization",
                        "Content-Type",
                        "Accept",
                        "Origin",
                        "X-Requested-With",
                        "X-Correlation-ID"
                )
        );

        configuration.setExposedHeaders(
                List.of("X-Correlation-ID")
        );

        configuration.setAllowCredentials(true);

        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration("/**", configuration);

        return source;
    }
}
