package com.pm.authservice.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "users")
public class User {

    @Id
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(nullable = false)
    private String fullName;

    @Column(nullable = false, unique = true)
    private String email;

    @Column
    private String password;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "user_roles",
            joinColumns = @JoinColumn(name = "user_id")
    )
    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 30)
    private Set<Role> roles = new LinkedHashSet<>();

    @Column(nullable = false)
    private Boolean enabled;

    @Column(name = "email_verified", nullable = false)
    private boolean emailVerified;

    @Column(name = "token_version", nullable = false)
    private long tokenVersion = 0L;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    protected User() {
    }

    private User(
            UUID id,
            String fullName,
            String email,
            String password,
            Set<Role> roles,
            Boolean enabled,
            boolean emailVerified
    ) {
        this.id = Objects.requireNonNull(id, "User ID is required");
        this.fullName = requireText(fullName, "Full name is required");
        this.email = requireText(email, "Email is required");

        if (password != null && password.isBlank()) {
            throw new IllegalArgumentException(
                    "Password cannot be blank."
            );
        }

        this.password = password;
        this.enabled = Objects.requireNonNull(
                enabled,
                "Enabled status is required"
        );

        if (roles == null || roles.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one role is required"
            );
        }

        this.roles = new LinkedHashSet<>(roles);
        this.emailVerified = emailVerified;
        this.tokenVersion = 0L;
    }

    /**
     * Standard password registration.
     * Newly registered password accounts must verify their email.
     */
    public static User register(
            String fullName,
            String email,
            String encodedPassword
    ) {
        return new User(
                UUID.randomUUID(),
                fullName,
                email,
                requireText(encodedPassword, "Encoded password is required"),
                Set.of(Role.USER),
                true,
                false
        );
    }

    /**
     * Google/OIDC registration.
     * Only call after Auth Service has validated Google's identity
     * and verified-email claim.
     */
    public static User registerGoogle(
            String fullName,
            String email
    ) {
        return new User(
                UUID.randomUUID(),
                fullName,
                email,
                null,
                Set.of(Role.USER),
                true,
                true
        );
    }

    /**
     * Deprecated compatibility factory.
     * The role argument is retained for source compatibility only.
     */
    @Deprecated
    public static User register(
            String fullName,
            String email,
            String encodedPassword,
            Role role
    ) {
        return new User(
                UUID.randomUUID(),
                fullName,
                email,
                requireText(encodedPassword, "Encoded password is required"),
                Set.of(Objects.requireNonNull(role, "Role is required")),
                true,
                false
        );
    }

    public void markEmailVerified() {
        if (this.emailVerified) {
            return;
        }

        this.emailVerified = true;
        incrementTokenVersion();
    }

    public void addPassword(String encodedPassword) {
        this.password = requireText(
                encodedPassword,
                "Encoded password is required"
        );
    }

    public void changePassword(String encodedPassword) {
        this.password = requireText(
                encodedPassword,
                "Encoded password is required"
        );

        incrementTokenVersion();
    }

    public void addRole(Role role) {
        Objects.requireNonNull(role, "Role is required");

        if (this.roles.add(role)) {
            incrementTokenVersion();
        }
    }

    public void removeRole(Role role) {
        Objects.requireNonNull(role, "Role is required");

        if (!this.roles.remove(role)) {
            return;
        }

        if (this.roles.isEmpty()) {
            this.roles.add(Role.USER);
        }

        incrementTokenVersion();
    }

    public boolean hasRole(Role role) {
        return roles.contains(role);
    }

    public void disable() {
        if (Boolean.TRUE.equals(this.enabled)) {
            this.enabled = false;
            incrementTokenVersion();
        }
    }

    public void enable() {
        this.enabled = true;
    }

    public void invalidateAccessTokens() {
        incrementTokenVersion();
    }

    private void incrementTokenVersion() {
        if (tokenVersion == Long.MAX_VALUE) {
            throw new IllegalStateException(
                    "User token version has reached its maximum value."
            );
        }

        tokenVersion++;
    }

    private static String requireText(
            String value,
            String message
    ) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }

        return value;
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public UUID getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getPassword() {
        return password;
    }

    public boolean hasPassword() {
        return password != null && !password.isBlank();
    }

    public Set<Role> getRoles() {
        return Collections.unmodifiableSet(roles);
    }

    @Deprecated
    public Role getRole() {
        return roles.iterator().next();
    }

    public Boolean getEnabled() {
        return enabled;
    }

    public boolean isEnabled() {
        return Boolean.TRUE.equals(enabled);
    }

    public boolean isEmailVerified() {
        return emailVerified;
    }

    public long getTokenVersion() {
        return tokenVersion;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}