package com.pm.authservice.security;

import com.pm.authservice.model.Role;
import com.pm.authservice.model.User;
import com.pm.authservice.repository.UserRepository;
import com.pm.authservice.util.JwtUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtUtil jwtUtil;
    private final UserRepository userRepository;

    public JwtAuthenticationFilter(
            JwtUtil jwtUtil,
            UserRepository userRepository
    ) {
        this.jwtUtil = jwtUtil;
        this.userRepository = userRepository;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getServletPath();

        return path.startsWith("/api/internal/v1/admin-accounts/")
                || path.startsWith("/api/internal/v1/tokens/");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");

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
            rejectAuthentication(response, "Bearer token is missing.");
            return;
        }

        if (!jwtUtil.validateAccessToken(token)) {
            rejectAuthentication(
                    response,
                    "Invalid or expired access token."
            );
            return;
        }

        try {
            String userIdClaim = jwtUtil.getUserIdFromToken(token);
            long tokenVersion = jwtUtil.getTokenVersionFromToken(token);

            UUID userId = UUID.fromString(userIdClaim);

            Optional<User> account =
                    userRepository.findByIdAndEnabledTrue(userId);

            if (account.isEmpty()) {
                rejectAuthentication(
                        response,
                        "Account is disabled or no longer exists."
                );
                return;
            }

            User user = account.get();

            if (user.getTokenVersion() != tokenVersion) {
                rejectAuthentication(
                        response,
                        "Access token has been revoked."
                );
                return;
            }

            Set<Role> roles = jwtUtil.getRolesFromToken(token);

            List<SimpleGrantedAuthority> authorities = roles.stream()
                    .map(role -> new SimpleGrantedAuthority(
                            "ROLE_" + role.name()
                    ))
                    .toList();

            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(
                            userId.toString(),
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
            rejectAuthentication(
                    response,
                    "Invalid access-token claims."
            );
            return;
        }

        filterChain.doFilter(request, response);
    }

    private void rejectAuthentication(
            HttpServletResponse response,
            String message
    ) throws IOException {

        SecurityContextHolder.clearContext();

        response.sendError(
                HttpServletResponse.SC_UNAUTHORIZED,
                message
        );
    }
}
