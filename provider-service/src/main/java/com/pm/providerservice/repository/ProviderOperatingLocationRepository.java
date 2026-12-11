package com.pm.providerservice.repository;

import com.pm.providerservice.domain.ProviderOperatingLocation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ProviderOperatingLocationRepository
        extends JpaRepository<ProviderOperatingLocation, UUID> {

    Optional<ProviderOperatingLocation>
    findByProviderProfile_Id(UUID providerProfileId);

    void deleteByProviderProfile_Id(UUID providerProfileId);
}