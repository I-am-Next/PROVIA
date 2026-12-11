package com.pm.authservice.service.impl;

import com.pm.authservice.dto.response.TokenIntrospectionResponse;
import com.pm.authservice.model.Role;
import com.pm.authservice.model.User;
import com.pm.authservice.repository.UserRepository;
import com.pm.authservice.service.AuthTokenIntrospectionService;
import com.pm.authservice.util.JwtUtil;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class AuthTokenIntrospectionServiceImpl
        implements AuthTokenIntrospectionService {

    private final JwtUtil jwtUtil;
    private final UserRepository userRepository;

    public AuthTokenIntrospectionServiceImpl(
            JwtUtil jwtUtil,
            UserRepository userRepository
    ) {
        this.jwtUtil = jwtUtil;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public TokenIntrospectionResponse introspect(String token) {

        if (!jwtUtil.validateAccessToken(token)) {
            return TokenIntrospectionResponse.inactive();
        }

        try {
            UUID userId = UUID.fromString(
                    jwtUtil.getUserIdFromToken(token)
            );

            long tokenVersion =
                    jwtUtil.getTokenVersionFromToken(token);

            Set<Role> tokenRoles =
                    jwtUtil.getRolesFromToken(token);

            User user = userRepository
                    .findByIdAndEnabledTrue(userId)
                    .orElse(null);

            if (user == null) {
                return TokenIntrospectionResponse.inactive();
            }

            if (user.getTokenVersion() != tokenVersion) {
                return TokenIntrospectionResponse.inactive();
            }

            if (!user.getRoles().equals(tokenRoles)) {
                return TokenIntrospectionResponse.inactive();
            }

            List<String> currentRoles = user.getRoles()
                    .stream()
                    .map(Enum::name)
                    .sorted()
                    .toList();

            return new TokenIntrospectionResponse(
                    true,
                    user.getId(),
                    user.getEmail(),
                    currentRoles,
                    user.getTokenVersion()
            );

        } catch (IllegalArgumentException exception) {
            return TokenIntrospectionResponse.inactive();
        }
    }
}