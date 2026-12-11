package com.pm.providerservice.repository;

import com.pm.providerservice.domain.ProviderQualification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProviderQualificationRepository
        extends JpaRepository<ProviderQualification, UUID> {

    List<ProviderQualification>
    findByProviderProfileIdOrderByCreatedAtDesc(UUID providerProfileId);

    Optional<ProviderQualification>
    findByIdAndProviderProfileId(UUID id, UUID providerProfileId);

    boolean existsByIdAndProviderProfileId(UUID id, UUID providerProfileId);
}