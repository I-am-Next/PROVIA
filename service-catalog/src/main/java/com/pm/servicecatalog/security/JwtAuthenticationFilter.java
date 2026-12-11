package com.pm.servicecatalog.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class JwtAuthenticationFilter
        extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private static final String CATALOG_PATH = "/catalog";
    private static final String ADMIN_PATH = "/catalog/admin/";

    private final JwtUtil jwtUtil;

    public JwtAuthenticationFilter(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    protected boolean shouldNotFilter(
            HttpServletRequest request
    ) {

        if (!HttpMethod.GET.matches(request.getMethod())) {
            return false;
        }

        String path = request.getServletPath();

        boolean catalogRead =
                CATALOG_PATH.equals(path)
                        || path.startsWith(CATALOG_PATH + "/");

        boolean administrativeEndpoint =
                path.startsWith(ADMIN_PATH)
                        || path.equals("/catalog/admin");

        return catalogRead && !administrativeEndpoint;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        /*
         * Preserve authentication established by the internal
         * administrator authentication filter.
         */
        var existingAuthentication =
                SecurityContextHolder.getContext()
                        .getAuthentication();

        if (existingAuthentication != null
                && existingAuthentication.isAuthenticated()) {
            filterChain.doFilter(request, response);
            return;
        }

        String authHeader =
                request.getHeader("Authorization");

        if (authHeader == null || authHeader.isBlank()) {
            filterChain.doFilter(request, response);
            return;
        }

        if (!authHeader.regionMatches(
                true,
                0,
                BEARER_PREFIX,
                0,
                BEARER_PREFIX.length()
        )) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = authHeader
                .substring(BEARER_PREFIX.length())
                .trim();

        if (token.isBlank()) {
            rejectAuthentication(response);
            return;
        }

        if (!jwtUtil.validateAccessToken(token)) {
            rejectAuthentication(response);
            return;
        }

        try {
            String userId =
                    jwtUtil.getUserIdFromToken(token);

            Set<String> roles =
                    jwtUtil.getRolesFromToken(token);

            var authorities = roles.stream()
                    .map(role ->
                            new SimpleGrantedAuthority("ROLE_" + role)
                    )
                    .collect(Collectors.toSet());

            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(
                            userId,
                            null,
                            authorities
                    );

            authentication.setDetails(
                    new WebAuthenticationDetailsSource()
                            .buildDetails(request)
            );

            SecurityContextHolder.getContext()
                    .setAuthentication(authentication);

        } catch (IllegalArgumentException exception) {
            rejectAuthentication(response);
            return;
        }

        filterChain.doFilter(request, response);
    }

    private void rejectAuthentication(
            HttpServletResponse response
    ) throws IOException {

        SecurityContextHolder.clearContext();

        response.sendError(
                HttpServletResponse.SC_UNAUTHORIZED,
                "Invalid or expired access token."
        );
    }
}
