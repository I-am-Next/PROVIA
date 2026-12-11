package com.pm.providerservice.api.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record PublicVerifiedSkillResponse(

        UUID assessmentId,

        List<String> verifiedSkills,

        Instant verifiedAt
) {
}