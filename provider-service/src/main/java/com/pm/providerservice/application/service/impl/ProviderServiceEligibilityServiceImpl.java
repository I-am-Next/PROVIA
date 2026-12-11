package com.pm.providerservice.application.service.impl;

import com.pm.providerservice.api.dto.response.ProviderServiceEligibilityResponse;
import com.pm.providerservice.application.service.ProviderServiceEligibilityService;
import com.pm.providerservice.client.CatalogClient;
import com.pm.providerservice.client.dto.ApiResponse;
import com.pm.providerservice.client.dto.CatalogServiceItemResponse;
import com.pm.providerservice.domain.ProviderProfile;
import com.pm.providerservice.domain.ProviderSkill;
import com.pm.providerservice.domain.ProviderSkillStatus;
import com.pm.providerservice.domain.ProviderVerificationStatus;
import com.pm.providerservice.exception.CatalogLookupException;
import com.pm.providerservice.exception.ProviderProfileNotFoundException;
import com.pm.providerservice.repository.ProviderProfileRepository;
import com.pm.providerservice.repository.ProviderSkillRepository;
import com.pm.providerservice.repository.ProviderVerificationRepository;
import feign.FeignException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ProviderServiceEligibilityServiceImpl
        implements ProviderServiceEligibilityService {

    private final ProviderProfileRepository profileRepository;
    private final ProviderSkillRepository skillRepository;
    private final ProviderVerificationRepository verificationRepository;
    private final CatalogClient catalogClient;

    public ProviderServiceEligibilityServiceImpl(
            ProviderProfileRepository profileRepository,
            ProviderSkillRepository skillRepository,
            ProviderVerificationRepository verificationRepository,
            CatalogClient catalogClient
    ) {
        this.profileRepository = profileRepository;
        this.skillRepository = skillRepository;
        this.verificationRepository = verificationRepository;
        this.catalogClient = catalogClient;
    }

    @Override
    public ProviderServiceEligibilityResponse checkEligibility(
            Jwt jwt,
            UUID serviceItemId
    ) {
        if (jwt == null
                || jwt.getSubject() == null
                || jwt.getSubject().isBlank()) {
            throw new IllegalArgumentException(
                    "Authenticated provider is required"
            );
        }

        ProviderProfile profile = profileRepository
                .findByAuthUserId(jwt.getSubject())
                .orElseThrow(ProviderProfileNotFoundException::new);

        return checkEligibility(profile.getId(), serviceItemId);
    }

    @Override
    public ProviderServiceEligibilityResponse checkEligibility(
            UUID providerProfileId,
            UUID serviceItemId
    ) {
        if (providerProfileId == null || serviceItemId == null) {
            throw new IllegalArgumentException(
                    "Provider profile and service item IDs are required"
            );
        }

        ProviderProfile profile = profileRepository
                .findById(providerProfileId)
                .orElseThrow(ProviderProfileNotFoundException::new);

        CatalogServiceItemResponse catalog =
                getCatalogService(serviceItemId);

        /*
         * The latest verification record is authoritative when it exists.
         *
         * This is essential for suspension: profile.isVerified() can remain
         * true while the latest verification status is SUSPENDED.
         *
         * The profile flag is retained as a legacy fallback for profiles
         * that predate the verification-record workflow.
         */
        ProviderVerificationStatus verificationStatus =
                verificationRepository
                        .findFirstByProviderProfile_IdOrderBySubmittedAtDesc(
                                profile.getId()
                        )
                        .map(verification -> verification.getStatus())
                        .orElse(
                                profile.isVerified()
                                        ? ProviderVerificationStatus.VERIFIED
                                        : ProviderVerificationStatus.PENDING_REVIEW
                        );

        boolean identityVerified =
                verificationStatus == ProviderVerificationStatus.VERIFIED;

        List<UUID> requiredSkillIds = catalog.requiredSkills()
                .stream()
                .filter(skill -> skill != null && skill.active())
                .map(skill -> skill.id())
                .filter(id -> id != null)
                .distinct()
                .toList();

        List<ProviderSkill> verifiedSkills =
                skillRepository.findAllByProviderProfile_IdAndStatus(
                        profile.getId(),
                        ProviderSkillStatus.VERIFIED
                );

        Set<UUID> verifiedSkillIds = verifiedSkills.stream()
                .map(ProviderSkill::getSkillId)
                .filter(id -> id != null)
                .collect(Collectors.toSet());

        List<UUID> verifiedRequiredSkillIds = requiredSkillIds.stream()
                .filter(verifiedSkillIds::contains)
                .toList();

        List<UUID> missingSkillIds = requiredSkillIds.stream()
                .filter(id -> !verifiedSkillIds.contains(id))
                .toList();

        String rule = catalog.qualificationRule() == null
                ? "ANY"
                : catalog.qualificationRule().trim().toUpperCase();

        boolean qualificationConfigured = !requiredSkillIds.isEmpty();

        boolean skillQualified = qualificationConfigured
                && switch (rule) {
            case "ALL" -> missingSkillIds.isEmpty();
            case "ANY" -> !verifiedRequiredSkillIds.isEmpty();
            default -> false;
        };

        boolean accountActive = profile.isAccountActive();
        boolean acceptingBookings = profile.isAcceptingBookings();

        boolean eligible =
                identityVerified
                        && accountActive
                        && acceptingBookings
                        && catalog.active()
                        && skillQualified;

        String reason = resolveReason(
                accountActive,
                acceptingBookings,
                verificationStatus,
                catalog.active(),
                qualificationConfigured,
                rule,
                skillQualified
        );

        return new ProviderServiceEligibilityResponse(
                profile.getId(),
                serviceItemId,
                identityVerified,
                catalog.active(),
                qualificationConfigured,
                eligible,
                rule,
                requiredSkillIds,
                verifiedRequiredSkillIds,
                missingSkillIds,
                reason
        );
    }

    private CatalogServiceItemResponse getCatalogService(
            UUID serviceItemId
    ) {
        try {
            ApiResponse<CatalogServiceItemResponse> response =
                    catalogClient.getServiceById(serviceItemId);

            if (response == null
                    || !response.success()
                    || response.data() == null) {
                throw new CatalogLookupException(
                        "Catalogue service could not be retrieved"
                );
            }

            return response.data();

        } catch (FeignException exception) {
            throw new CatalogLookupException(
                    "Catalogue service is temporarily unavailable"
            );
        }
    }

    private String resolveReason(
            boolean accountActive,
            boolean acceptingBookings,
            ProviderVerificationStatus verificationStatus,
            boolean catalogueActive,
            boolean qualificationConfigured,
            String rule,
            boolean skillQualified
    ) {
        if (!accountActive) {
            return "Provider account is deactivated";
        }

        if (verificationStatus == ProviderVerificationStatus.SUSPENDED) {
            return "Provider identity verification is suspended";
        }

        if (verificationStatus != ProviderVerificationStatus.VERIFIED) {
            return "Provider identity verification is not active";
        }

        if (!acceptingBookings) {
            return "Provider is not accepting bookings";
        }

        if (!catalogueActive) {
            return "Catalogue service is inactive";
        }

        if (!qualificationConfigured) {
            return "Catalogue service has no required skills configured";
        }

        if (!skillQualified) {
            return "Provider does not satisfy the required skill qualification rule: "
                    + rule;
        }

        return "Provider is eligible for this service";
    }
}
