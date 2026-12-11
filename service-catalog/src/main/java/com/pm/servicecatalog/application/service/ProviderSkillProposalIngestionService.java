package com.pm.servicecatalog.application.service;

import com.pm.contracts.provider.ProviderSkillProposedEvent;
import com.pm.servicecatalog.domain.model.ProviderSkillProposal;
import com.pm.servicecatalog.infrastructure.persistence.jpa.JpaProviderSkillProposalRepository;
import com.pm.servicecatalog.infrastructure.persistence.jpa.JpaServiceCategoryRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProviderSkillProposalIngestionService {

    private final JpaProviderSkillProposalRepository proposalRepository;
    private final JpaServiceCategoryRepository categoryRepository;

    public ProviderSkillProposalIngestionService(
            JpaProviderSkillProposalRepository proposalRepository,
            JpaServiceCategoryRepository categoryRepository
    ) {
        this.proposalRepository = proposalRepository;
        this.categoryRepository = categoryRepository;
    }

    @Transactional
    public void ingest(ProviderSkillProposedEvent event) {
        validateEvent(event);

        var existing = proposalRepository.findBySourceEventId(
                event.eventId()
        );

        if (existing.isPresent()) {
            if (!existing.get().getId().equals(event.proposalId())) {
                throw new IllegalStateException(
                        "Source event ID is already associated with "
                                + "a different proposal ID"
                );
            }
            return;
        }

        categoryRepository.findByIdAndActiveTrue(event.categoryId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Active service category not found: "
                                + event.categoryId()
                ));

        ProviderSkillProposal proposal = ProviderSkillProposal.submit(
                event.proposalId(),
                event.eventId(),
                event.providerId(),
                event.categoryId(),
                event.proposedSkillName(),
                event.description()
        );

        try {
            proposalRepository.saveAndFlush(proposal);
        } catch (DataIntegrityViolationException exception) {
            /*
             * A concurrent consumer may have inserted the same event.
             * Confirm that it is the same proposal before treating this
             * as a harmless duplicate.
             */
            var duplicate = proposalRepository.findBySourceEventId(
                    event.eventId()
            );

            if (duplicate.isPresent()
                    && duplicate.get().getId().equals(event.proposalId())) {
                return;
            }

            throw exception;
        }
    }

    private void validateEvent(ProviderSkillProposedEvent event) {
        if (event == null) {
            throw new IllegalArgumentException(
                    "Provider skill proposal event is required"
            );
        }

        if (event.eventId() == null
                || event.proposalId() == null
                || event.providerId() == null
                || event.categoryId() == null) {
            throw new IllegalArgumentException(
                    "Provider skill proposal event contains missing IDs"
            );
        }

        if (event.eventVersion() <= 0) {
            throw new IllegalArgumentException(
                    "Invalid provider skill proposal event version"
            );
        }

        if (event.proposedSkillName() == null
                || event.proposedSkillName().isBlank()) {
            throw new IllegalArgumentException(
                    "Proposed skill name is required"
            );
        }
    }
}