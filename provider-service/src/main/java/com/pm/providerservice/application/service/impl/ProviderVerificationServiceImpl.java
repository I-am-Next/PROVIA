package com.pm.providerservice.application.service.impl;

import com.pm.contracts.provider.ProviderIdentityVerificationStatus;
import com.pm.contracts.provider.ProviderIdentityVerificationUpdatedEvent;
import com.pm.providerservice.api.dto.request.ReviewProviderVerificationRequest;
import com.pm.providerservice.api.dto.request.SubmitProviderVerificationRequest;
import com.pm.providerservice.api.dto.response.ProviderVerificationResponse;
import com.pm.providerservice.application.ports.OutboxDomainEventPublisher;
import com.pm.providerservice.application.service.ProviderVerificationService;
import com.pm.providerservice.client.MediaValidationClient;
import com.pm.providerservice.client.dto.MediaValidationApiResponse;
import com.pm.providerservice.domain.ProviderProfile;
import com.pm.providerservice.domain.ProviderVerification;
import com.pm.providerservice.domain.ProviderVerificationStatus;
import com.pm.providerservice.exception.MediaValidationException;
import com.pm.providerservice.exception.ProviderProfileNotFoundException;
import com.pm.providerservice.repository.ProviderProfileRepository;
import com.pm.providerservice.repository.ProviderVerificationRepository;
import feign.FeignException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class ProviderVerificationServiceImpl
        implements ProviderVerificationService {

    private static final String EXPECTED_MEDIA_TYPE = "DOCUMENT";
    private static final String EXPECTED_VISIBILITY = "PRIVATE";
    private static final int EVENT_VERSION = 1;

    private final ProviderProfileRepository profileRepository;
    private final ProviderVerificationRepository verificationRepository;
    private final MediaValidationClient mediaValidationClient;
    private final OutboxDomainEventPublisher outboxEventPublisher;

    public ProviderVerificationServiceImpl(
            ProviderProfileRepository profileRepository,
            ProviderVerificationRepository verificationRepository,
            MediaValidationClient mediaValidationClient,
            OutboxDomainEventPublisher outboxEventPublisher
    ) {
        this.profileRepository = profileRepository;
        this.verificationRepository = verificationRepository;
        this.mediaValidationClient = mediaValidationClient;
        this.outboxEventPublisher = outboxEventPublisher;
    }

    @Override
    public ProviderVerificationResponse submit(
            Jwt jwt,
            SubmitProviderVerificationRequest request
    ) {
        requireAuthenticatedUser(jwt);

        if (request == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Verification submission is required"
            );
        }

        ProviderProfile profile = profileRepository
                .findByAuthUserId(jwt.getSubject())
                .orElseThrow(ProviderProfileNotFoundException::new);

        boolean pendingExists = verificationRepository
                .existsByProviderProfile_IdAndStatus(
                        profile.getId(),
                        ProviderVerificationStatus.PENDING_REVIEW
                );

        if (pendingExists) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A verification submission is already awaiting review"
            );
        }

        validateDocument(
                request.identityDocumentMediaId(),
                jwt.getTokenValue()
        );

        validateDocument(
                request.proofOfAddressMediaId(),
                jwt.getTokenValue()
        );

        ProviderVerification verification = ProviderVerification.submit(
                profile,
                request.identityDocumentMediaId(),
                request.proofOfAddressMediaId()
        );

        profile.revokeVerification();

        ProviderVerification saved;

        try {
            saved = verificationRepository.saveAndFlush(verification);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A verification submission is already awaiting review",
                    exception
            );
        }

        publishVerificationEvent(saved);

        return ProviderVerificationResponse.from(saved);
    }

    @Override
    public ProviderVerificationResponse getMyVerification(Jwt jwt) {
        requireAuthenticatedUser(jwt);

        ProviderProfile profile = profileRepository
                .findByAuthUserId(jwt.getSubject())
                .orElseThrow(ProviderProfileNotFoundException::new);

        ProviderVerification verification = verificationRepository
                .findFirstByProviderProfile_IdOrderBySubmittedAtDesc(
                        profile.getId()
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No provider verification submission was found"
                ));

        return ProviderVerificationResponse.from(verification);
    }

    @Override
    public List<ProviderVerificationResponse> getPendingVerifications() {
        return verificationRepository
                .findAllByStatusOrderBySubmittedAtAsc(
                        ProviderVerificationStatus.PENDING_REVIEW
                )
                .stream()
                .map(ProviderVerificationResponse::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ProviderVerificationResponse getVerification(
            UUID verificationId
    ) {
        return ProviderVerificationResponse.from(
                getVerificationEntity(verificationId)
        );
    }

    @Override
    public ProviderVerificationResponse approve(
            Jwt reviewer,
            UUID verificationId,
            ReviewProviderVerificationRequest request
    ) {
        requireAuthenticatedUser(reviewer);

        ProviderVerification verification =
                getVerificationEntity(verificationId);

        verification.approve(
                reviewer.getSubject(),
                requireReviewNote(request)
        );

        verification.getProviderProfile().verify();

        return saveAndPublishReview(verification);
    }

    @Override
    public ProviderVerificationResponse reject(
            Jwt reviewer,
            UUID verificationId,
            ReviewProviderVerificationRequest request
    ) {
        requireAuthenticatedUser(reviewer);

        ProviderVerification verification =
                getVerificationEntity(verificationId);

        verification.reject(
                reviewer.getSubject(),
                requireReviewNote(request)
        );

        verification.getProviderProfile().revokeVerification();

        return saveAndPublishReview(verification);
    }

    @Override
    public ProviderVerificationResponse requestResubmission(
            Jwt reviewer,
            UUID verificationId,
            ReviewProviderVerificationRequest request
    ) {
        requireAuthenticatedUser(reviewer);

        ProviderVerification verification =
                getVerificationEntity(verificationId);

        verification.requestResubmission(
                reviewer.getSubject(),
                requireReviewNote(request)
        );

        verification.getProviderProfile().revokeVerification();

        return saveAndPublishReview(verification);
    }

    @Override
    public ProviderVerificationResponse suspend(
            Jwt reviewer,
            UUID verificationId,
            ReviewProviderVerificationRequest request
    ) {
        requireAuthenticatedUser(reviewer);

        ProviderVerification verification =
                getVerificationEntity(verificationId);

        verification.suspend(
                reviewer.getSubject(),
                requireReviewNote(request)
        );

        /*
         * Suspension is represented by the latest verification record.
         * Existing verified provider skills remain untouched.
         */
        return saveAndPublishReview(verification);
    }

    @Override
    public ProviderVerificationResponse reinstate(
            Jwt reviewer,
            UUID verificationId,
            ReviewProviderVerificationRequest request
    ) {
        requireAuthenticatedUser(reviewer);

        ProviderVerification verification =
                getVerificationEntity(verificationId);

        verification.reinstate(
                reviewer.getSubject(),
                requireReviewNote(request)
        );

        /*
         * Restore identity verification only.
         * This does not reactivate a separately deactivated account.
         */
        verification.getProviderProfile().verify();

        return saveAndPublishReview(verification);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProviderVerificationResponse> getVerificationHistory(
            UUID providerProfileId
    ) {
        if (providerProfileId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Provider profile ID is required"
            );
        }

        if (!profileRepository.existsById(providerProfileId)) {
            throw new ProviderProfileNotFoundException();
        }

        return verificationRepository
                .findAllByProviderProfile_IdOrderBySubmittedAtDesc(
                        providerProfileId
                )
                .stream()
                .map(ProviderVerificationResponse::from)
                .toList();
    }

    private ProviderVerificationResponse saveAndPublishReview(
            ProviderVerification verification
    ) {
        /*
         * Flush the status change before publishing so that the event
         * contains the updated optimistic-lock version.
         * The outbox record is written in the same transaction.
         */
        ProviderVerification saved =
                verificationRepository.saveAndFlush(verification);

        publishVerificationEvent(saved);

        return ProviderVerificationResponse.from(saved);
    }

    private void publishVerificationEvent(
            ProviderVerification verification
    ) {
        ProviderProfile profile = verification.getProviderProfile();

        Long stateVersion = verification.getVersion();

        if (stateVersion == null) {
            throw new IllegalStateException(
                    "Verification version was not generated before event publication"
            );
        }

        ProviderIdentityVerificationStatus eventStatus =
                ProviderIdentityVerificationStatus.valueOf(
                        verification.getStatus().name()
                );

        ProviderIdentityVerificationUpdatedEvent event =
                new ProviderIdentityVerificationUpdatedEvent(
                        UUID.randomUUID(),
                        EVENT_VERSION,
                        Instant.now(),
                        profile.getId(),
                        verification.getId(),
                        eventStatus,
                        verification.getSubmittedAt(),
                        verification.getReviewedAt(),
                        verification.getReviewedBy(),
                        stateVersion
                );

        outboxEventPublisher.publish(event);
    }

    private ProviderVerification getVerificationEntity(
            UUID verificationId
    ) {
        if (verificationId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Verification ID is required"
            );
        }

        return verificationRepository.findById(verificationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Provider verification was not found"
                ));
    }

    private String requireReviewNote(
            ReviewProviderVerificationRequest request
    ) {
        if (request == null
                || request.note() == null
                || request.note().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A review note is required"
            );
        }

        if (request.note().length() > 2000) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Review note cannot exceed 2000 characters"
            );
        }

        return request.note().trim();
    }

    private void requireAuthenticatedUser(Jwt jwt) {
        if (jwt == null
                || jwt.getSubject() == null
                || jwt.getSubject().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authenticated user is required"
            );
        }
    }

    private void validateDocument(
            String mediaId,
            String authorization
    ) {
        if (mediaId == null || mediaId.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Verification document media ID is required"
            );
        }

        String normalizedMediaId = mediaId.trim();

        try {
            MediaValidationApiResponse response =
                    mediaValidationClient.validateMedia(
                            normalizedMediaId,
                            EXPECTED_MEDIA_TYPE,
                            EXPECTED_VISIBILITY,
                            "Bearer " + authorization
                    );

            if (response == null
                    || !response.success()
                    || response.data() == null
                    || !response.data().valid()
                    || !normalizedMediaId.equals(response.data().mediaId())
                    || !EXPECTED_MEDIA_TYPE.equals(
                    response.data().mediaType()
            )
                    || !EXPECTED_VISIBILITY.equals(
                    response.data().visibility()
            )) {

                throw new MediaValidationException(
                        "The submitted document is invalid or inaccessible"
                );
            }

        } catch (FeignException exception) {
            throw new MediaValidationException(
                    "Unable to validate the verification document with Media Service"
            );
        }
    }
}
