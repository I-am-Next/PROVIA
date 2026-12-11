package com.pm.providerservice.repository;

import com.pm.providerservice.domain.ProviderSkill;
import com.pm.providerservice.domain.ProviderSkillStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProviderSkillRepository
        extends JpaRepository<ProviderSkill, UUID> {

    List<ProviderSkill> findAllByProviderProfile_IdOrderByCreatedAtDesc(
            UUID providerProfileId
    );

    Optional<ProviderSkill> findByIdAndProviderProfile_Id(
            UUID id,
            UUID providerProfileId
    );

    Optional<ProviderSkill> findByProviderProfile_IdAndSkillId(
            UUID providerProfileId,
            UUID skillId
    );

    boolean existsByProviderProfile_IdAndSkillId(
            UUID providerProfileId,
            UUID skillId
    );

    List<ProviderSkill> findAllByStatusOrderByCreatedAtAsc(
            ProviderSkillStatus status
    );

    List<ProviderSkill> findAllByProviderProfile_IdAndStatus(
            UUID providerProfileId,
            ProviderSkillStatus status
    );

    List<ProviderSkill> findAllByIdInAndProviderProfile_Id(
            List<UUID> ids,
            UUID providerProfileId
    );

    List<ProviderSkill> findAllByProviderProfile_IdAndStatusIn(
            UUID providerProfileId,
            List<ProviderSkillStatus> statuses
    );
}