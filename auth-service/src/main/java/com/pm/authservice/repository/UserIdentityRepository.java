package com.pm.authservice.repository;

import com.pm.authservice.model.IdentityProvider;
import com.pm.authservice.model.UserIdentity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UserIdentityRepository
        extends JpaRepository<UserIdentity, UUID> {

    Optional<UserIdentity> findByProviderAndProviderSubject(
            IdentityProvider provider,
            String providerSubject
    );

    Optional<UserIdentity> findByUserIdAndProvider(
            UUID userId,
            IdentityProvider provider
    );

    boolean existsByProviderAndProviderSubject(
            IdentityProvider provider,
            String providerSubject
    );
}