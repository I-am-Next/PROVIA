
package com.pm.authservice.service.impl;

import com.pm.authservice.dto.request.AdminUserSearchRequest;
import com.pm.authservice.dto.response.AdminUserDirectoryResponse;
import com.pm.authservice.dto.response.AdminUserIdentityResponse;
import com.pm.authservice.exception.AdminUserNotFoundException;
import com.pm.authservice.model.Role;
import com.pm.authservice.model.User;
import com.pm.authservice.repository.UserRepository;
import com.pm.authservice.service.AdminUserAdministrationService;
import com.pm.authservice.service.RedisRefreshTokenService;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class AdminUserAdministrationServiceImpl
        implements AdminUserAdministrationService {

    private final UserRepository userRepository;
    private final RedisRefreshTokenService refreshTokenService;

    public AdminUserAdministrationServiceImpl(
            UserRepository userRepository,
            RedisRefreshTokenService refreshTokenService
    ) {
        this.userRepository = userRepository;
        this.refreshTokenService = refreshTokenService;
    }

    @Override
    @Transactional(readOnly = true)
    public AdminUserDirectoryResponse searchUsers(
            AdminUserSearchRequest request
    ) {
        Pageable pageable = PageRequest.of(
                request.resolvedPage(),
                request.resolvedSize()
        );

        Specification<User> specification =
                buildSpecification(request);

        Page<User> result = userRepository.findAll(
                specification,
                pageable
        );

        List<AdminUserIdentityResponse> users =
                result.getContent()
                        .stream()
                        .map(this::toResponse)
                        .toList();

        return new AdminUserDirectoryResponse(
                users,
                result.getTotalElements(),
                result.getTotalPages(),
                result.getNumber(),
                result.getSize()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public boolean userExists(UUID userId) {
        return userRepository.existsById(userId);
    }

    @Override
    @Transactional(readOnly = true)
    public AdminUserIdentityResponse findById(UUID userId) {
        User user = findUser(userId);
        return toResponse(user);
    }

    @Override
    @Transactional
    public AdminUserIdentityResponse suspend(UUID userId) {
        User user = findUser(userId);

        ensureNotAdministrator(user);

        // disable() increments tokenVersion when the account
        // transitions from enabled to disabled.
        user.disable();

        // Persist the new token version before revoking
        // all refresh tokens associated with this user.
        User savedUser = userRepository.saveAndFlush(user);

        // Revoke refresh sessions across all devices.
        // This also runs for an already-disabled account,
        // ensuring no remaining refresh sessions survive.
        refreshTokenService.deleteByUserId(userId);

        return toResponse(savedUser);
    }

    @Override
    @Transactional
    public AdminUserIdentityResponse reactivate(UUID userId) {
        User user = findUser(userId);

        ensureNotAdministrator(user);

        if (!user.isEnabled()) {
            user.enable();

            user = userRepository.saveAndFlush(user);
        }

        // Do not restore previous refresh tokens or access tokens.
        // The user must authenticate again.
        return toResponse(user);
    }

    private User findUser(UUID userId) {
        if (userId == null) {
            throw new IllegalArgumentException(
                    "User ID must not be null."
            );
        }

        return userRepository.findById(userId)
                .orElseThrow(() -> new AdminUserNotFoundException(
                        "User account not found: " + userId
                ));
    }

    private void ensureNotAdministrator(User user) {
        if (user.hasRole(Role.ADMIN)) {
            throw new IllegalStateException(
                    "Administrator accounts cannot be suspended "
                            + "or reactivated through user administration."
            );
        }
    }

    private Specification<User> buildSpecification(
            AdminUserSearchRequest request
    ) {
        return (root, query, criteriaBuilder) -> {

            List<Predicate> predicates = new ArrayList<>();

            if (request.search() != null
                    && !request.search().isBlank()) {

                String search = "%"
                        + request.search().trim().toLowerCase()
                        + "%";

                predicates.add(
                        criteriaBuilder.or(
                                criteriaBuilder.like(
                                        criteriaBuilder.lower(
                                                root.get("fullName")
                                        ),
                                        search
                                ),
                                criteriaBuilder.like(
                                        criteriaBuilder.lower(
                                                root.get("email")
                                        ),
                                        search
                                )
                        )
                );
            }

            if (request.role() != null) {
                predicates.add(
                        criteriaBuilder.isMember(
                                request.role(),
                                root.get("roles")
                        )
                );
            }

            if (request.enabled() != null) {
                predicates.add(
                        criteriaBuilder.equal(
                                root.get("enabled"),
                                request.enabled()
                        )
                );
            }

            if (request.emailVerified() != null) {
                predicates.add(
                        criteriaBuilder.equal(
                                root.get("emailVerified"),
                                request.emailVerified()
                        )
                );
            }

            return criteriaBuilder.and(
                    predicates.toArray(new Predicate[0])
            );
        };
    }

    private AdminUserIdentityResponse toResponse(User user) {
        return new AdminUserIdentityResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRoles(),
                user.isEnabled(),
                user.isEmailVerified(),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }
}
