package com.pm.providerservice.repository;

import com.pm.providerservice.domain.ProviderProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProviderProfileRepository
        extends JpaRepository<ProviderProfile, UUID>,
        JpaSpecificationExecutor<ProviderProfile> {

    Optional<ProviderProfile> findByAuthUserId(String authUserId);

    List<ProviderProfile> findByCategoryIgnoreCase(String category);

    boolean existsByAuthUserId(String authUserId);
}