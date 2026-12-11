package com.pm.providerservice.application.service;

import com.pm.contracts.provider.ProviderSkillProposalReviewedEvent;

public interface ProviderSkillProposalReviewService {

    void handleProposalReview(
            ProviderSkillProposalReviewedEvent event
    );
}