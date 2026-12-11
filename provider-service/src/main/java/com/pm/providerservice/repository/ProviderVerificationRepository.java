package com.pm.providerservice.repository;

import com.pm.providerservice.domain.ProviderVerification;
import com.pm.providerservice.domain.ProviderVerificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProviderVerificationRepository
        extends JpaRepository<ProviderVerification, UUID> {

    Optional<ProviderVerification>
    findFirstByProviderProfile_IdOrderBySubmittedAtDesc(
            UUID providerProfileId
    );

    List<ProviderVerification>
    findAllByProviderProfile_IdOrderBySubmittedAtDesc(
            UUID providerProfileId
    );

    Optional<ProviderVerification>
    findByIdAndProviderProfile_Id(
            UUID verificationId,
            UUID providerProfileId
    );

    List<ProviderVerification>
    findAllByStatusOrderBySubmittedAtAsc(
            ProviderVerificationStatus status
    );

    boolean existsByProviderProfile_IdAndStatus(
            UUID providerProfileId,
            ProviderVerificationStatus status
    );
}