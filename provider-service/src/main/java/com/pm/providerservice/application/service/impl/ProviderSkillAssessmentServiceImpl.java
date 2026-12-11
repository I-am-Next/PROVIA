package com.pm.providerservice.application.service.impl;

import com.pm.contracts.provider.ProviderSkillVerificationUpdatedEvent;
import com.pm.contracts.provider.SkillAssessmentCompletedEvent;
import com.pm.contracts.provider.SkillAssessmentRequestedEvent;
import com.pm.contracts.provider.SkillAssessmentScheduledEvent;
import com.pm.contracts.provider.SkillAssessmentStartedEvent;
import com.pm.contracts.provider.SkillVerificationStatus;
import com.pm.providerservice.application.ports.OutboxDomainEventPublisher;
import com.pm.providerservice.application.service.ProviderSkillAssessmentService;
import com.pm.providerservice.client.MediaValidationClient;
import com.pm.providerservice.client.dto.MediaValidationApiResponse;
import com.pm.providerservice.domain.ProviderProfile;
import com.pm.providerservice.domain.ProviderSkill;
import com.pm.providerservice.domain.ProviderSkillAssessment;
import com.pm.providerservice.domain.ProviderSkillStatus;
import com.pm.providerservice.domain.SkillAssessmentType;
import com.pm.providerservice.exception.MediaValidationException;
import com.pm.providerservice.exception.ProviderProfileNotFoundException;
import com.pm.providerservice.repository.ProviderProfileRepository;
import com.pm.providerservice.repository.ProviderSkillAssessmentRepository;
import com.pm.providerservice.repository.ProviderSkillRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional
public class ProviderSkillAssessmentServiceImpl
        implements ProviderSkillAssessmentService {

    private static final String DOCUMENT_TYPE = "DOCUMENT";
    private static final String PRIVATE_VISIBILITY = "PRIVATE";

    private final ProviderSkillAssessmentRepository assessmentRepository;
    private final ProviderProfileRepository profileRepository;
    private final MediaValidationClient mediaValidationClient;
    private final OutboxDomainEventPublisher outboxEventPublisher;
    private final ProviderSkillRepository providerSkillRepository;

    public ProviderSkillAssessmentServiceImpl(
            ProviderSkillAssessmentRepository assessmentRepository,
            ProviderProfileRepository profileRepository,
            MediaValidationClient mediaValidationClient,
            OutboxDomainEventPublisher outboxEventPublisher,
            ProviderSkillRepository providerSkillRepository
    ) {
        this.assessmentRepository = assessmentRepository;
        this.profileRepository = profileRepository;
        this.mediaValidationClient = mediaValidationClient;
        this.outboxEventPublisher = outboxEventPublisher;
        this.providerSkillRepository = providerSkillRepository;
    }

    // ---------------------------------------------------------
    // PROVIDER OPERATIONS
    // ---------------------------------------------------------

    @Override
    public ProviderSkillAssessment requestAssessment(
            Jwt jwt,
            SkillAssessmentType assessmentType,
            List<UUID> providerSkillIds
    ) {
        ProviderProfile profile = getMyProfile(jwt);

        List<ProviderSkill> skills = loadInitialAssessmentSkills(
                profile,
                providerSkillIds
        );

        ProviderSkillAssessment assessment =
                ProviderSkillAssessment.forProviderSkills(
                        profile,
                        assessmentType,
                        skills
                );

        assessment = assessmentRepository.saveAndFlush(assessment);

        SkillAssessmentRequestedEvent event =
                new SkillAssessmentRequestedEvent(
                        UUID.randomUUID(),
                        1,
                        Instant.now(),
                        assessment.getId(),
                        profile.getId(),
                        profile.getAuthUserId(),
                        assessment.getAssessmentType().name(),
                        List.of(),
                        getProviderSkillIds(assessment)
                );

        outboxEventPublisher.publish(event);

        return assessment;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProviderSkillAssessment> getMyAssessments(Jwt jwt) {
        ProviderProfile profile = getMyProfile(jwt);

        return assessmentRepository
                .findAllByProviderProfile_IdOrderByCreatedAtDesc(
                        profile.getId()
                );
    }

    @Override
    @Transactional(readOnly = true)
    public ProviderSkillAssessment getMyAssessment(
            Jwt jwt,
            UUID assessmentId
    ) {
        ProviderProfile profile = getMyProfile(jwt);

        return assessmentRepository
                .findByIdAndProviderProfile_Id(
                        assessmentId,
                        profile.getId()
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Skill assessment not found"
                ));
    }

    @Override
    public ProviderSkillAssessment createReassessment(
            Jwt jwt,
            UUID previousAssessmentId,
            List<UUID> providerSkillIds
    ) {
        ProviderProfile profile = getMyProfile(jwt);

        /*
         * Lock the previous assessment before checking whether
         * another reassessment attempt already exists.
         */
        ProviderSkillAssessment previousAssessment =
                assessmentRepository
                        .findByIdAndProviderIdForUpdate(
                                previousAssessmentId,
                                profile.getId()
                        )
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Previous assessment not found"
                        ));

        if (assessmentRepository.existsByPreviousAssessment_Id(
                previousAssessmentId
        )) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A reassessment attempt already exists"
            );
        }

        List<ProviderSkill> skills = loadAssessableSkills(
                profile,
                providerSkillIds
        );

        validateReassessmentSkills(previousAssessment, skills);

        ProviderSkillAssessment reassessment =
                ProviderSkillAssessment.forProviderSkills(
                        profile,
                        previousAssessment.getAssessmentType(),
                        skills,
                        previousAssessment
                );

        reassessment = assessmentRepository.saveAndFlush(reassessment);

        SkillAssessmentRequestedEvent event =
                new SkillAssessmentRequestedEvent(
                        UUID.randomUUID(),
                        1,
                        Instant.now(),
                        reassessment.getId(),
                        profile.getId(),
                        profile.getAuthUserId(),
                        reassessment.getAssessmentType().name(),
                        List.of(),
                        getProviderSkillIds(reassessment)
                );

        outboxEventPublisher.publish(event);

        return reassessment;
    }

    // ---------------------------------------------------------
    // ADMIN OPERATIONS
    // ---------------------------------------------------------

    @Override
    public ProviderSkillAssessment scheduleAssessment(
            Jwt adminJwt,
            UUID assessmentId,
            Instant scheduledAt
    ) {
        String adminUserId = getAuthenticatedUserId(adminJwt);

        ProviderSkillAssessment assessment =
                getAssessmentForUpdate(assessmentId);

        assessment.schedule(adminUserId, scheduledAt);

        assessment = assessmentRepository.save(assessment);

        ProviderProfile profile = assessment.getProviderProfile();

        SkillAssessmentScheduledEvent event =
                new SkillAssessmentScheduledEvent(
                        UUID.randomUUID(),
                        1,
                        Instant.now(),
                        assessment.getId(),
                        profile.getId(),
                        profile.getAuthUserId(),
                        assessment.getAssessorUserId(),
                        assessment.getScheduledAt()
                );

        outboxEventPublisher.publish(event);

        return assessment;
    }

    @Override
    public ProviderSkillAssessment startAssessment(
            Jwt adminJwt,
            UUID assessmentId
    ) {
        getAuthenticatedUserId(adminJwt);

        ProviderSkillAssessment assessment =
                getAssessmentForUpdate(assessmentId);

        assessment.start();

        assessment = assessmentRepository.save(assessment);

        ProviderProfile profile = assessment.getProviderProfile();

        SkillAssessmentStartedEvent event =
                new SkillAssessmentStartedEvent(
                        UUID.randomUUID(),
                        1,
                        Instant.now(),
                        assessment.getId(),
                        profile.getId(),
                        profile.getAuthUserId(),
                        assessment.getAssessorUserId()
                );

        outboxEventPublisher.publish(event);

        return assessment;
    }

    @Override
    public ProviderSkillAssessment verifyAssessment(
            Jwt adminJwt,
            UUID assessmentId,
            String notes,
            List<UUID> evidenceMediaIds
    ) {
        String authorization = getAuthorizationHeader(adminJwt);

        validateEvidence(evidenceMediaIds, authorization);

        ProviderSkillAssessment assessment =
                getAssessmentForUpdate(assessmentId);

        assessment.markVerified(notes, evidenceMediaIds);

        assessment = assessmentRepository.saveAndFlush(assessment);

        publishAssessmentCompletedEvent(assessment);

        return assessment;
    }

    @Override
    public ProviderSkillAssessment rejectAssessment(
            Jwt adminJwt,
            UUID assessmentId,
            String notes,
            List<UUID> evidenceMediaIds
    ) {
        String authorization = getAuthorizationHeader(adminJwt);

        validateEvidence(evidenceMediaIds, authorization);

        ProviderSkillAssessment assessment =
                getAssessmentForUpdate(assessmentId);

        assessment.reject(notes, evidenceMediaIds);

        assessment = assessmentRepository.saveAndFlush(assessment);

        publishAssessmentCompletedEvent(assessment);

        return assessment;
    }

    @Override
    public ProviderSkillAssessment requireReassessment(
            Jwt adminJwt,
            UUID assessmentId,
            String notes,
            List<UUID> evidenceMediaIds,
            LocalDate reassessmentDueDate
    ) {
        String authorization = getAuthorizationHeader(adminJwt);

        validateEvidence(evidenceMediaIds, authorization);

        ProviderSkillAssessment assessment =
                getAssessmentForUpdate(assessmentId);

        assessment.requireReassessment(
                notes,
                evidenceMediaIds,
                reassessmentDueDate
        );

        assessment = assessmentRepository.saveAndFlush(assessment);

        publishAssessmentCompletedEvent(assessment);

        return assessment;
    }

    // ---------------------------------------------------------
    // ASSESSMENT EVENT PUBLICATION
    // ---------------------------------------------------------

    private void publishAssessmentCompletedEvent(
            ProviderSkillAssessment assessment
    ) {
        ProviderProfile profile = assessment.getProviderProfile();

        List<ProviderSkill> skills = assessment.getProviderSkills();

        if (skills.isEmpty()) {
            throw new IllegalStateException(
                    "Cannot publish skill verification for an assessment "
                            + "without registered provider skills"
            );
        }

        List<UUID> providerSkillIds = getProviderSkillIds(assessment);

        SkillVerificationStatus verificationStatus =
                resolveVerificationStatus(assessment);

        SkillAssessmentCompletedEvent completedEvent =
                new SkillAssessmentCompletedEvent(
                        UUID.randomUUID(),
                        1,
                        Instant.now(),
                        assessment.getId(),
                        profile.getId(),
                        profile.getAuthUserId(),
                        assessment.getStatus().name(),
                        assessment.getOutcome().name(),
                        assessment.getAssessorUserId(),
                        assessment.getAssessedSkills(),
                        assessment.getReassessmentDueDate(),
                        providerSkillIds
                );

        // The assessment result is always published.
        outboxEventPublisher.publish(completedEvent);

        /*
         * A reassessment request is not a verification-state change.
         *
         * Keep the existing provider skill status and search qualification
         * unchanged while the provider is awaiting reassessment.
         */
        if (verificationStatus == SkillVerificationStatus.REASSESSMENT_REQUIRED) {
            return;
        }

        /*
         * Successful initial assessment or reassessment:
         * the provider skill becomes VERIFIED.
         *
         * Failed initial assessment:
         * the provider skill becomes REJECTED.
         *
         * Failed reassessment:
         * an existing VERIFIED qualification is REVOKED.
         */
        for (ProviderSkill skill : skills) {

            ProviderSkillStatus newStatus;

            if (verificationStatus == SkillVerificationStatus.VERIFIED) {
                newStatus = ProviderSkillStatus.VERIFIED;

            } else if (verificationStatus == SkillVerificationStatus.REJECTED) {

                boolean isReassessment =
                        assessment.getPreviousAssessment() != null;

                boolean wasPreviouslyVerified =
                        skill.getStatus() == ProviderSkillStatus.VERIFIED;

                newStatus = isReassessment && wasPreviouslyVerified
                        ? ProviderSkillStatus.REVOKED
                        : ProviderSkillStatus.REJECTED;

            } else {
                throw new IllegalStateException(
                        "Unsupported verification status: " + verificationStatus
                );
            }

            skill.updateVerificationStatus(newStatus);
        }

        providerSkillRepository.saveAllAndFlush(skills);

        /*
         * Publish one authoritative verification update per provider skill.
         */
        for (ProviderSkill skill : skills) {

            SkillVerificationStatus effectiveStatus =
                    toSkillVerificationStatus(skill.getStatus());

            Instant verifiedAt =
                    effectiveStatus == SkillVerificationStatus.VERIFIED
                            ? assessment.getCompletedAt()
                            : null;

            long stateVersion = skill.getVersion() == null
                    ? 0L
                    : skill.getVersion();

            ProviderSkillVerificationUpdatedEvent verificationEvent =
                    new ProviderSkillVerificationUpdatedEvent(
                            UUID.randomUUID(),
                            1,
                            Instant.now(),
                            skill.getId(),
                            profile.getId(),
                            skill.getSkillId(),
                            assessment.getId(),
                            effectiveStatus,
                            verifiedAt,
                            null,
                            stateVersion
                    );

            outboxEventPublisher.publish(verificationEvent);
        }
    }

    private SkillVerificationStatus resolveVerificationStatus(
            ProviderSkillAssessment assessment
    ) {
        return switch (assessment.getStatus()) {
            case VERIFIED -> SkillVerificationStatus.VERIFIED;

            case REJECTED -> SkillVerificationStatus.REJECTED;

            case REASSESSMENT_REQUIRED ->
                    SkillVerificationStatus.REASSESSMENT_REQUIRED;

            default -> throw new IllegalStateException(
                    "Unsupported assessment completion status: "
                            + assessment.getStatus()
            );
        };
    }

    private ProviderSkillStatus toProviderSkillStatus(
            SkillVerificationStatus status
    ) {
        return switch (status) {
            case VERIFIED -> ProviderSkillStatus.VERIFIED;

            case REJECTED -> ProviderSkillStatus.REJECTED;

            case REASSESSMENT_REQUIRED ->
                    ProviderSkillStatus.REASSESSMENT_REQUIRED;

            default -> throw new IllegalArgumentException(
                    "Unsupported provider skill verification status: "
                            + status
            );
        };
    }

    private List<ProviderSkill> loadInitialAssessmentSkills(
            ProviderProfile profile,
            List<UUID> providerSkillIds
    ) {
        List<ProviderSkill> skills = loadAssessableSkills(
                profile,
                providerSkillIds
        );

        for (ProviderSkill skill : skills) {
            ProviderSkillStatus status = skill.getStatus();

            if (status != ProviderSkillStatus.PENDING_VERIFICATION
                    && status != ProviderSkillStatus.CATALOG_APPROVED) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Only skills awaiting initial verification can be submitted "
                                + "for an initial assessment"
                );
            }
        }

        return skills;
    }

    private void validateReassessmentSkills(
            ProviderSkillAssessment previousAssessment,
            List<ProviderSkill> requestedSkills
    ) {
        Set<UUID> previousSkillIds = previousAssessment
                .getProviderSkills()
                .stream()
                .map(ProviderSkill::getId)
                .collect(java.util.stream.Collectors.toSet());

        Set<UUID> requestedSkillIds = requestedSkills
                .stream()
                .map(ProviderSkill::getId)
                .collect(java.util.stream.Collectors.toSet());

        if (!previousSkillIds.equals(requestedSkillIds)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A reassessment must include exactly the skills "
                            + "from the previous assessment"
            );
        }
    }

    // ---------------------------------------------------------
    // PROVIDER SKILL VALIDATION
    // ---------------------------------------------------------

    private List<ProviderSkill> loadAssessableSkills(
            ProviderProfile profile,
            List<UUID> providerSkillIds
    ) {
        if (providerSkillIds == null || providerSkillIds.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "At least one provider skill is required"
            );
        }

        Set<UUID> uniqueIds = new HashSet<>(providerSkillIds);

        if (uniqueIds.size() != providerSkillIds.size()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Duplicate provider skill IDs are not allowed"
            );
        }

        if (uniqueIds.contains(null)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Provider skill IDs cannot contain null values"
            );
        }

        List<ProviderSkill> skills =
                providerSkillRepository
                        .findAllByIdInAndProviderProfile_Id(
                                providerSkillIds,
                                profile.getId()
                        );

        if (skills.size() != providerSkillIds.size()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "One or more selected skills do not belong to your profile"
            );
        }

        for (ProviderSkill skill : skills) {

            if (skill.getSkillId() == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Proposed skills must be approved by the catalogue "
                                + "before assessment"
                );
            }

            ProviderSkillStatus status = skill.getStatus();

            if (status == ProviderSkillStatus.PROPOSED
                    || status == ProviderSkillStatus.CATALOG_REJECTED
                    || status == ProviderSkillStatus.REVOKED
                    || status == ProviderSkillStatus.SUSPENDED) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "A selected skill is not eligible for assessment"
                );
            }
        }

        return skills;
    }

    private SkillVerificationStatus toSkillVerificationStatus(
            ProviderSkillStatus status
    ) {
        return switch (status) {
            case PENDING_VERIFICATION, CATALOG_APPROVED ->
                    SkillVerificationStatus.PENDING;

            case VERIFIED ->
                    SkillVerificationStatus.VERIFIED;

            case REJECTED ->
                    SkillVerificationStatus.REJECTED;

            case REASSESSMENT_REQUIRED ->
                    SkillVerificationStatus.REASSESSMENT_REQUIRED;

            case REVOKED ->
                    SkillVerificationStatus.REVOKED;

            case SUSPENDED ->
                    SkillVerificationStatus.SUSPENDED;

            case PROPOSED, CATALOG_REJECTED ->
                    throw new IllegalArgumentException(
                            "Catalogue proposal status cannot be published "
                                    + "as a verification status: " + status
                    );
        };
    }

    private List<UUID> getProviderSkillIds(
            ProviderSkillAssessment assessment
    ) {
        return assessment.getProviderSkills()
                .stream()
                .map(ProviderSkill::getId)
                .toList();
    }

    // ---------------------------------------------------------
    // GENERAL HELPERS
    // ---------------------------------------------------------

    private ProviderProfile getMyProfile(Jwt jwt) {
        String userId = getAuthenticatedUserId(jwt);

        return profileRepository
                .findByAuthUserId(userId)
                .orElseThrow(ProviderProfileNotFoundException::new);
    }

    private String getAuthenticatedUserId(Jwt jwt) {
        if (jwt == null
                || jwt.getSubject() == null
                || jwt.getSubject().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authenticated user is required"
            );
        }

        return jwt.getSubject();
    }

    private String getAuthorizationHeader(Jwt jwt) {
        return "Bearer " + getToken(jwt);
    }

    private String getToken(Jwt jwt) {
        getAuthenticatedUserId(jwt);

        if (jwt.getTokenValue() == null
                || jwt.getTokenValue().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication token is required"
            );
        }

        return jwt.getTokenValue();
    }

    private ProviderSkillAssessment getAssessmentForUpdate(
            UUID assessmentId
    ) {
        return assessmentRepository
                .findByIdForUpdate(assessmentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Skill assessment not found"
                ));
    }

    private void validateEvidence(
            List<UUID> evidenceMediaIds,
            String authorization
    ) {
        if (evidenceMediaIds == null || evidenceMediaIds.isEmpty()) {
            return;
        }

        Set<UUID> uniqueIds = new HashSet<>(evidenceMediaIds);

        if (uniqueIds.contains(null)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Evidence media IDs cannot contain null values"
            );
        }

        if (uniqueIds.size() != evidenceMediaIds.size()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Duplicate evidence media IDs are not allowed"
            );
        }

        for (UUID mediaId : evidenceMediaIds) {

            MediaValidationApiResponse response =
                    mediaValidationClient.validateMedia(
                            mediaId.toString(),
                            DOCUMENT_TYPE,
                            PRIVATE_VISIBILITY,
                            authorization
                    );

            if (response == null
                    || !response.success()
                    || response.data() == null
                    || !response.data().valid()) {

                throw new MediaValidationException(
                        "Assessment evidence is invalid: " + mediaId
                );
            }
        }
    }
}