package com.pm.providerservice.repository;

import com.pm.providerservice.domain.ProviderCertification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProviderCertificationRepository
        extends JpaRepository<ProviderCertification, UUID> {

    List<ProviderCertification>
    findByProviderProfileIdOrderByCreatedAtDesc(UUID providerProfileId);

    Optional<ProviderCertification>
    findByIdAndProviderProfileId(UUID id, UUID providerProfileId);

    boolean existsByIdAndProviderProfileId(UUID id, UUID providerProfileId);
}