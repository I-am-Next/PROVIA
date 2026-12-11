package com.pm.providerservice.repository;

import com.pm.providerservice.domain.ProviderAccountStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ProviderAccountStatusHistoryRepository
        extends JpaRepository<ProviderAccountStatusHistory, UUID> {

    List<ProviderAccountStatusHistory>
    findAllByProviderProfile_IdOrderByChangedAtDesc(UUID providerProfileId);
}