package com.pm.servicecatalog.infrastructure.persistence.jpa;

import com.pm.servicecatalog.domain.model.ProviderSkillProposal;
import com.pm.servicecatalog.domain.model.ProviderSkillProposalStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface JpaProviderSkillProposalRepository
        extends JpaRepository<ProviderSkillProposal, UUID> {

    boolean existsBySourceEventId(UUID sourceEventId);

    Optional<ProviderSkillProposal> findBySourceEventId(
            UUID sourceEventId
    );

    List<ProviderSkillProposal> findAllByStatusOrderByCreatedAtAsc(
            ProviderSkillProposalStatus status
    );

    Optional<ProviderSkillProposal> findByIdAndStatus(
            UUID id,
            ProviderSkillProposalStatus status
    );
}