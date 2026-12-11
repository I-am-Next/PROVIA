package com.pm.providerservice.application.service.impl;

import com.pm.providerservice.api.dto.request.CreateCertificationRequest;
import com.pm.providerservice.api.dto.request.CreateQualificationRequest;
import com.pm.providerservice.api.dto.request.UpdateCertificationRequest;
import com.pm.providerservice.api.dto.request.UpdateQualificationRequest;
import com.pm.providerservice.api.dto.response.OwnerCertificationResponse;
import com.pm.providerservice.api.dto.response.OwnerQualificationResponse;
import com.pm.providerservice.api.dto.response.PublicCertificationResponse;
import com.pm.providerservice.api.dto.response.PublicQualificationResponse;
import com.pm.providerservice.application.mapper.ProviderCredentialEventMapper;
import com.pm.providerservice.application.mapper.ProviderCredentialMapper;
import com.pm.providerservice.application.ports.OutboxDomainEventPublisher;
import com.pm.providerservice.application.service.ProviderCredentialService;
import com.pm.providerservice.client.MediaValidationClient;
import com.pm.providerservice.client.dto.MediaValidationApiResponse;
import com.pm.providerservice.domain.CredentialVerificationStatus;
import com.pm.providerservice.domain.ProviderCertification;
import com.pm.providerservice.domain.ProviderProfile;
import com.pm.providerservice.domain.ProviderQualification;
import com.pm.providerservice.exception.CredentialNotFoundException;
import com.pm.providerservice.exception.MediaValidationException;
import com.pm.providerservice.exception.ProviderProfileNotFoundException;
import com.pm.providerservice.repository.ProviderCertificationRepository;
import com.pm.providerservice.repository.ProviderProfileRepository;
import com.pm.providerservice.repository.ProviderQualificationRepository;
import feign.FeignException;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class ProviderCredentialServiceImpl
        implements ProviderCredentialService {

    private static final String DOCUMENT_TYPE = "DOCUMENT";
    private static final String PRIVATE_VISIBILITY = "PRIVATE";

    private final ProviderQualificationRepository qualificationRepository;
    private final ProviderCertificationRepository certificationRepository;
    private final ProviderProfileRepository profileRepository;
    private final ProviderCredentialMapper mapper;
    private final MediaValidationClient mediaValidationClient;
    private final ProviderCredentialEventMapper eventMapper;
    private final OutboxDomainEventPublisher outboxEventPublisher;

    public ProviderCredentialServiceImpl(
            ProviderQualificationRepository qualificationRepository,
            ProviderCertificationRepository certificationRepository,
            ProviderProfileRepository profileRepository,
            ProviderCredentialMapper mapper,
            MediaValidationClient mediaValidationClient,
            ProviderCredentialEventMapper eventMapper,
            OutboxDomainEventPublisher outboxEventPublisher
    ) {
        this.qualificationRepository = qualificationRepository;
        this.certificationRepository = certificationRepository;
        this.profileRepository = profileRepository;
        this.mapper = mapper;
        this.mediaValidationClient = mediaValidationClient;
        this.eventMapper = eventMapper;
        this.outboxEventPublisher = outboxEventPublisher;
    }

    @Override
    public OwnerQualificationResponse createQualification(
            Jwt jwt,
            CreateQualificationRequest request
    ) {
        validateQualificationRequest(
                request.title(),
                request.institution(),
                request.dateAwarded()
        );

        ProviderProfile profile = getMyProfile(jwt);

        validateEvidence(jwt, request.evidenceMediaId());

        ProviderQualification qualification = new ProviderQualification(
                profile,
                request.title().trim(),
                request.institution().trim(),
                normalize(request.fieldOfStudy()),
                request.dateAwarded(),
                request.evidenceMediaId()
        );

        ProviderQualification savedQualification =
                qualificationRepository.save(qualification);

        outboxEventPublisher.publish(
                eventMapper.toCreatedEvent(savedQualification)
        );

        return mapper.toOwnerResponse(savedQualification);
    }

    @Override
    public List<OwnerQualificationResponse> getMyQualifications(Jwt jwt) {
        ProviderProfile profile = getMyProfile(jwt);

        return qualificationRepository
                .findByProviderProfileIdOrderByCreatedAtDesc(profile.getId())
                .stream()
                .map(mapper::toOwnerResponse)
                .toList();
    }

    @Override
    public OwnerQualificationResponse updateQualification(
            Jwt jwt,
            UUID qualificationId,
            UpdateQualificationRequest request
    ) {
        validateQualificationRequest(
                request.title(),
                request.institution(),
                request.dateAwarded()
        );

        ProviderProfile profile = getMyProfile(jwt);

        ProviderQualification qualification =
                qualificationRepository
                        .findByIdAndProviderProfileId(
                                qualificationId,
                                profile.getId()
                        )
                        .orElseThrow(CredentialNotFoundException::new);

        validateEvidence(jwt, request.evidenceMediaId());

        qualification.updateDetails(
                request.title().trim(),
                request.institution().trim(),
                normalize(request.fieldOfStudy()),
                request.dateAwarded(),
                request.evidenceMediaId()
        );

        outboxEventPublisher.publish(
                eventMapper.toUpdatedEvent(qualification)
        );

        return mapper.toOwnerResponse(qualification);
    }

    @Override
    public void deleteQualification(
            Jwt jwt,
            UUID qualificationId
    ) {
        ProviderProfile profile = getMyProfile(jwt);

        ProviderQualification qualification =
                qualificationRepository
                        .findByIdAndProviderProfileId(
                                qualificationId,
                                profile.getId()
                        )
                        .orElseThrow(CredentialNotFoundException::new);

        outboxEventPublisher.publish(
                eventMapper.toDeletedEvent(qualification)
        );

        qualificationRepository.delete(qualification);
    }

    @Override
    public List<PublicQualificationResponse> getPublicQualifications(
            UUID providerId
    ) {
        ensureProviderExists(providerId);

        return qualificationRepository
                .findByProviderProfileIdOrderByCreatedAtDesc(providerId)
                .stream()
                .filter(qualification ->
                        qualification.getVerificationStatus()
                                == CredentialVerificationStatus.VERIFIED
                )
                .map(mapper::toPublicResponse)
                .toList();
    }

    @Override
    public OwnerCertificationResponse createCertification(
            Jwt jwt,
            CreateCertificationRequest request
    ) {
        validateCertificationRequest(
                request.name(),
                request.issuingOrganization(),
                request.dateIssued(),
                request.expiryDate()
        );

        ProviderProfile profile = getMyProfile(jwt);

        validateEvidence(jwt, request.evidenceMediaId());

        ProviderCertification certification = new ProviderCertification(
                profile,
                request.name().trim(),
                request.issuingOrganization().trim(),
                normalize(request.certificateNumber()),
                request.dateIssued(),
                request.expiryDate(),
                request.evidenceMediaId()
        );

        ProviderCertification savedCertification =
                certificationRepository.save(certification);

        outboxEventPublisher.publish(
                eventMapper.toCreatedEvent(savedCertification)
        );

        return mapper.toOwnerResponse(savedCertification);
    }

    @Override
    public List<OwnerCertificationResponse> getMyCertifications(Jwt jwt) {
        ProviderProfile profile = getMyProfile(jwt);

        return certificationRepository
                .findByProviderProfileIdOrderByCreatedAtDesc(profile.getId())
                .stream()
                .map(mapper::toOwnerResponse)
                .toList();
    }

    @Override
    public OwnerCertificationResponse updateCertification(
            Jwt jwt,
            UUID certificationId,
            UpdateCertificationRequest request
    ) {
        validateCertificationRequest(
                request.name(),
                request.issuingOrganization(),
                request.dateIssued(),
                request.expiryDate()
        );

        ProviderProfile profile = getMyProfile(jwt);

        ProviderCertification certification =
                certificationRepository
                        .findByIdAndProviderProfileId(
                                certificationId,
                                profile.getId()
                        )
                        .orElseThrow(CredentialNotFoundException::new);

        validateEvidence(jwt, request.evidenceMediaId());

        certification.updateDetails(
                request.name().trim(),
                request.issuingOrganization().trim(),
                normalize(request.certificateNumber()),
                request.dateIssued(),
                request.expiryDate(),
                request.evidenceMediaId()
        );

        outboxEventPublisher.publish(
                eventMapper.toUpdatedEvent(certification)
        );

        return mapper.toOwnerResponse(certification);
    }

    @Override
    public void deleteCertification(
            Jwt jwt,
            UUID certificationId
    ) {
        ProviderProfile profile = getMyProfile(jwt);

        ProviderCertification certification =
                certificationRepository
                        .findByIdAndProviderProfileId(
                                certificationId,
                                profile.getId()
                        )
                        .orElseThrow(CredentialNotFoundException::new);

        outboxEventPublisher.publish(
                eventMapper.toDeletedEvent(certification)
        );

        certificationRepository.delete(certification);
    }


    @Override
    public List<PublicCertificationResponse> getPublicCertifications(
            UUID providerId
    ) {
        ensureProviderExists(providerId);

        return certificationRepository
                .findByProviderProfileIdOrderByCreatedAtDesc(providerId)
                .stream()
                .filter(certification ->
                        certification.getVerificationStatus()
                                == CredentialVerificationStatus.VERIFIED
                )
                .map(mapper::toPublicResponse)
                .toList();
    }

    private ProviderProfile getMyProfile(Jwt jwt) {
        return profileRepository.findByAuthUserId(jwt.getSubject())
                .orElseThrow(ProviderProfileNotFoundException::new);
    }

    private void ensureProviderExists(UUID providerId) {
        if (!profileRepository.existsById(providerId)) {
            throw new ProviderProfileNotFoundException();
        }
    }

    private void validateEvidence(Jwt jwt, UUID mediaId) {
        if (mediaId == null) {
            return;
        }

        try {
            MediaValidationApiResponse response =
                    mediaValidationClient.validateMedia(
                            mediaId.toString(),
                            DOCUMENT_TYPE,
                            PRIVATE_VISIBILITY,
                            "Bearer " + jwt.getTokenValue()
                    );

            if (response == null
                    || !response.success()
                    || response.data() == null
                    || !response.data().valid()
                    || !mediaId.toString().equals(response.data().mediaId())
                    || !DOCUMENT_TYPE.equals(response.data().mediaType())
                    || !PRIVATE_VISIBILITY.equals(response.data().visibility())) {

                throw new MediaValidationException(
                        "The uploaded file is not a valid private document owned by you"
                );
            }

        } catch (FeignException exception) {
            if (exception.status() == 400
                    || exception.status() == 403
                    || exception.status() == 404) {
                throw new MediaValidationException(
                        "The uploaded document is invalid or does not belong to you"
                );
            }

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Media Service is currently unavailable"
            );
        }
    }

    private void validateQualificationRequest(
            String title,
            String institution,
            LocalDate dateAwarded
    ) {
        if (title == null || title.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Qualification title is required"
            );
        }

        if (institution == null || institution.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Institution is required"
            );
        }

        if (dateAwarded != null && dateAwarded.isAfter(LocalDate.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Date awarded cannot be in the future"
            );
        }
    }

    private void validateCertificationRequest(
            String name,
            String organization,
            LocalDate dateIssued,
            LocalDate expiryDate
    ) {
        if (name == null || name.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Certification name is required"
            );
        }

        if (organization == null || organization.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Issuing organization is required"
            );
        }

        if (dateIssued != null && dateIssued.isAfter(LocalDate.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Date issued cannot be in the future"
            );
        }

        if (dateIssued != null
                && expiryDate != null
                && expiryDate.isBefore(dateIssued)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Expiry date cannot be before date issued"
            );
        }
    }

    private String normalize(String value) {
        return value == null || value.isBlank()
                ? null
                : value.trim();
    }
}