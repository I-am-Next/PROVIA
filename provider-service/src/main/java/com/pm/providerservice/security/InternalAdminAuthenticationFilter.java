package com.pm.providerservice.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Component
public class InternalAdminAuthenticationFilter
        extends OncePerRequestFilter {

    private static final String INTERNAL_PATH = "/internal/admin/";
    private static final String SECRET_HEADER = "X-Internal-Service-Key";

    private final byte[] expectedSecret;

    public InternalAdminAuthenticationFilter(
            @Value("${provia.admin.internal-secret}") String internalSecret
    ) {
        if (internalSecret == null || internalSecret.isBlank()
                || internalSecret.length() < 32) {
            throw new IllegalStateException(
                    "Provider Service internal admin secret must contain "
                            + "at least 32 characters"
            );
        }

        this.expectedSecret = internalSecret.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith(INTERNAL_PATH);
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String suppliedSecret = request.getHeader(SECRET_HEADER);

        if (suppliedSecret == null || suppliedSecret.isBlank()) {
            response.sendError(
                    HttpServletResponse.SC_UNAUTHORIZED,
                    "Internal service authentication is required"
            );
            return;
        }

        byte[] suppliedBytes =
                suppliedSecret.getBytes(StandardCharsets.UTF_8);

        if (!MessageDigest.isEqual(expectedSecret, suppliedBytes)) {
            response.sendError(
                    HttpServletResponse.SC_UNAUTHORIZED,
                    "Invalid internal service credentials"
            );
            return;
        }

        filterChain.doFilter(request, response);
    }
}