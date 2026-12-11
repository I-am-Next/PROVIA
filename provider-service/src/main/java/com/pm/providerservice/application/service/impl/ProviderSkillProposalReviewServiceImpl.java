package com.pm.providerservice.application.service.impl;

import com.pm.contracts.provider.ProviderSkillProposalReviewedEvent;
import com.pm.contracts.provider.SkillProposalStatus;
import com.pm.providerservice.application.service.ProviderSkillProposalReviewService;
import com.pm.providerservice.domain.ProviderSkill;
import com.pm.providerservice.domain.ProviderSkillStatus;
import com.pm.providerservice.repository.ProviderSkillRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class ProviderSkillProposalReviewServiceImpl
        implements ProviderSkillProposalReviewService {

    private final ProviderSkillRepository skillRepository;

    public ProviderSkillProposalReviewServiceImpl(
            ProviderSkillRepository skillRepository
    ) {
        this.skillRepository = skillRepository;
    }

    @Override
    @Transactional
    public void handleProposalReview(
            ProviderSkillProposalReviewedEvent event
    ) {
        if (event == null || event.proposalId() == null
                || event.providerId() == null
                || event.status() == null) {
            throw new IllegalArgumentException(
                    "Invalid provider skill proposal review event"
            );
        }

        ProviderSkill skill = skillRepository
                .findByIdAndProviderProfile_Id(
                        event.proposalId(),
                        event.providerId()
                )
                .orElseThrow(() -> new IllegalStateException(
                        "Provider skill proposal not found: "
                                + event.proposalId()
                ));

        /*
         * Kafka provides at-least-once delivery.
         * Repeated review events must not apply the same decision twice.
         */
        if (skill.getStatus() == ProviderSkillStatus.CATALOG_APPROVED
                || skill.getStatus() == ProviderSkillStatus.CATALOG_REJECTED) {

            if (event.status() == SkillProposalStatus.APPROVED
                    && skill.getStatus() == ProviderSkillStatus.CATALOG_APPROVED
                    && skill.getSkillId().equals(event.canonicalSkillId())) {
                return;
            }

            if (event.status() == SkillProposalStatus.REJECTED
                    && skill.getStatus() == ProviderSkillStatus.CATALOG_REJECTED) {
                return;
            }

            throw new IllegalStateException(
                    "Conflicting catalogue decision received for proposal "
                            + event.proposalId()
            );
        }

        if (skill.getStatus() != ProviderSkillStatus.PROPOSED) {
            throw new IllegalStateException(
                    "Proposal is not awaiting catalogue review"
            );
        }

        switch (event.status()) {
            case APPROVED, DUPLICATE -> {
                UUID canonicalSkillId = event.canonicalSkillId();

                if (canonicalSkillId == null) {
                    throw new IllegalStateException(
                            "Approved proposal must include canonicalSkillId"
                    );
                }

                skill.approveProposal(canonicalSkillId);
            }

            case REJECTED -> skill.rejectProposal();

            case PENDING_REVIEW -> throw new IllegalStateException(
                    "A pending review is not a final catalogue decision"
            );
        }

        skillRepository.save(skill);
    }
}