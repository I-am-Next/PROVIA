package com.pm.servicecatalog.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.UUID;

@Component
public class InternalAdminAuthenticationFilter
        extends OncePerRequestFilter {

    private static final String ADMIN_PATH = "/catalog/admin";

    private static final String INTERNAL_SECRET_HEADER =
            "X-Internal-Service-Key";

    private static final String ADMIN_ACCOUNT_HEADER =
            "X-Admin-Account-Id";

    private static final String ADMIN_AUTH_USER_HEADER =
            "X-Admin-Auth-User-Id";

    private final String internalServiceKey;

    public InternalAdminAuthenticationFilter(
            @Value("${catalog.internal-admin.service-key:}")
            String internalServiceKey
    ) {
        this.internalServiceKey = internalServiceKey;
    }

    @Override
    protected boolean shouldNotFilter(
            HttpServletRequest request
    ) {
        String path = request.getServletPath();

        return !(
                path.equals(ADMIN_PATH)
                        || path.startsWith(ADMIN_PATH + "/")
        );
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String suppliedSecret =
                request.getHeader(INTERNAL_SECRET_HEADER);

        /*
         * No internal secret means this may be a normal
         * administrator JWT request. Let JwtAuthenticationFilter
         * handle it.
         */
        if (suppliedSecret == null || suppliedSecret.isBlank()) {
            filterChain.doFilter(request, response);
            return;
        }

        if (!isValidInternalSecret(suppliedSecret)) {
            reject(response);
            return;
        }

        String adminAccountId =
                request.getHeader(ADMIN_ACCOUNT_HEADER);

        String adminAuthUserId =
                request.getHeader(ADMIN_AUTH_USER_HEADER);

        if (!isValidUuid(adminAccountId)
                || !isValidUuid(adminAuthUserId)) {
            reject(response);
            return;
        }

        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(
                        adminAuthUserId,
                        null,
                        List.of(
                                new SimpleGrantedAuthority("ROLE_ADMIN")
                        )
                );

        authentication.setDetails(
                new InternalAdminAuthenticationDetails(
                        UUID.fromString(adminAccountId),
                        UUID.fromString(adminAuthUserId),
                        request.getRemoteAddr()
                )
        );

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);

        filterChain.doFilter(request, response);
    }

    private boolean isValidInternalSecret(String suppliedSecret) {

        if (internalServiceKey == null
                || internalServiceKey.isBlank()) {
            return false;
        }

        return MessageDigest.isEqual(
                internalServiceKey.getBytes(StandardCharsets.UTF_8),
                suppliedSecret.getBytes(StandardCharsets.UTF_8)
        );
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

    private void reject(HttpServletResponse response)
            throws IOException {

        SecurityContextHolder.clearContext();

        response.sendError(
                HttpServletResponse.SC_UNAUTHORIZED,
                "Invalid internal administrator authentication."
        );
    }

    public record InternalAdminAuthenticationDetails(
            UUID adminAccountId,
            UUID adminAuthUserId,
            String remoteAddress
    ) {
    }
}
