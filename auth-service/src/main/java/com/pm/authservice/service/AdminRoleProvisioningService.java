package com.pm.authservice.service;

import com.pm.authservice.dto.response.AdminRoleProvisioningResponse;
import com.pm.authservice.exception.InvalidTokenException;
import com.pm.authservice.model.Role;
import com.pm.authservice.model.User;
import com.pm.authservice.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class AdminRoleProvisioningService {

    private final UserRepository userRepository;

    public AdminRoleProvisioningService(
            UserRepository userRepository
    ) {
        this.userRepository = userRepository;
    }

    @Transactional
    public AdminRoleProvisioningResponse grantAdminRole(String email) {

        User user = findAccount(email);

        if (!user.isEnabled()) {
            throw new IllegalStateException(
                    "Cannot grant administrator access to a disabled account."
            );
        }

        user.addRole(Role.ADMIN);

        User savedUser = userRepository.save(user);

        return toResponse(savedUser);
    }

    @Transactional
    public AdminRoleProvisioningResponse revokeAdminRole(String email) {

        User user = findAccount(email);

        user.removeRole(Role.ADMIN);

        User savedUser = userRepository.save(user);

        return toResponse(savedUser);
    }

    private User findAccount(String email) {

        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException(
                    "Email is required."
            );
        }

        String normalizedEmail = email.trim()
                .toLowerCase(Locale.ROOT);

        return userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new InvalidTokenException(
                        "The requested account does not exist."
                ));
    }

    private AdminRoleProvisioningResponse toResponse(User user) {

        List<String> roles = user.getRoles()
                .stream()
                .map(Enum::name)
                .sorted()
                .toList();

        return new AdminRoleProvisioningResponse(
                user.getId(),
                user.getEmail(),
                roles,
                user.isEnabled(),
                user.getTokenVersion()
        );
    }
}
