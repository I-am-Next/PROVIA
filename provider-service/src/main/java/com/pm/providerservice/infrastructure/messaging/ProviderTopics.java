package com.pm.providerservice.infrastructure.messaging;

public final class ProviderTopics {

    private ProviderTopics() {
    }

    public static final String PROVIDER_EVENTS =
            "provider-events";

    public static final String PROVIDER_SERVICE_EVENTS =
            "provider-service-events";

    public static final String PROVIDER_CREDENTIAL_EVENTS =
            "provider-credential-events";

    public static final String PROVIDER_SKILL_ASSESSMENT_EVENTS =
            "provider-skill-assessment-events";

    public static final String PROVIDER_SKILL_PROPOSAL_EVENTS =
            "provider-skill-proposal-events";

    public static final String PROVIDER_SKILL_PROPOSAL_REVIEWED =
            "provider-skill-proposal-reviewed";
}