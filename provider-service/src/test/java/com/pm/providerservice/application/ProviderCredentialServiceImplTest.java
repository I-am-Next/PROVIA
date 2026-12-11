
package com.pm.providerservice.application;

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
import com.pm.providerservice.application.service.impl.ProviderCredentialServiceImpl;
import com.pm.providerservice.client.MediaValidationClient;
import com.pm.providerservice.client.dto.MediaValidationApiResponse;
import com.pm.providerservice.client.dto.MediaValidationData;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProviderCredentialServiceImplTest {

    @Mock
    private ProviderQualificationRepository qualificationRepository;

    @Mock
    private ProviderCertificationRepository certificationRepository;

    @Mock
    private ProviderProfileRepository profileRepository;

    @Mock
    private MediaValidationClient mediaValidationClient;

    @Mock
    private OutboxDomainEventPublisher outboxEventPublisher;

    @Spy
    private ProviderCredentialMapper mapper =
            new ProviderCredentialMapper();

    @Spy
    private ProviderCredentialEventMapper eventMapper =
            new ProviderCredentialEventMapper();

    @InjectMocks
    private ProviderCredentialServiceImpl service;

    private UUID authUserId;
    private UUID providerProfileId;
    private Jwt jwt;

    @BeforeEach
    void setUp() {
        authUserId = UUID.randomUUID();
        providerProfileId = UUID.randomUUID();

        jwt = Jwt.withTokenValue("test-access-token")
                .subject(authUserId.toString())
                .claim("email", "provider@example.com")
                .header("alg", "none")
                .build();
    }

    // =========================================================
    // TEST FIXTURES
    // =========================================================

    private ProviderProfile providerProfile() {
        ProviderProfile profile = new ProviderProfile(
                authUserId.toString(),
                "Emmanuel Services",
                "Engineering",
                "provider@example.com"
        );

        ReflectionTestUtils.setField(
                profile,
                "id",
                providerProfileId
        );

        return profile;
    }

    private void mockProviderProfile(ProviderProfile profile) {
        when(profileRepository.findByAuthUserId(authUserId.toString()))
                .thenReturn(Optional.of(profile));
    }

    private ProviderQualification qualification(
            ProviderProfile profile,
            UUID qualificationId,
            UUID evidenceMediaId
    ) {
        ProviderQualification qualification =
                new ProviderQualification(
                        profile,
                        "B.Sc. Computer Engineering",
                        "University of Abuja",
                        "Computer Engineering",
                        LocalDate.of(2020, 6, 15),
                        evidenceMediaId
                );

        ReflectionTestUtils.setField(
                qualification,
                "id",
                qualificationId
        );

        return qualification;
    }

    private ProviderCertification certification(
            ProviderProfile profile,
            UUID certificationId,
            UUID evidenceMediaId
    ) {
        ProviderCertification certification =
                new ProviderCertification(
                        profile,
                        "AWS Solutions Architect",
                        "Amazon Web Services",
                        "AWS-12345",
                        LocalDate.of(2023, 5, 10),
                        LocalDate.of(2027, 5, 10),
                        evidenceMediaId
                );

        ReflectionTestUtils.setField(
                certification,
                "id",
                certificationId
        );

        return certification;
    }

    private void mockValidEvidence(UUID mediaId) {
        when(mediaValidationClient.validateMedia(
                eq(mediaId.toString()),
                eq("DOCUMENT"),
                eq("PRIVATE"),
                eq("Bearer test-access-token")
        )).thenReturn(
                new MediaValidationApiResponse(
                        true,
                        new MediaValidationData(
                                mediaId.toString(),
                                "DOCUMENT",
                                "PRIVATE",
                                true
                        ),
                        null
                )
        );
    }

    // =========================================================
    // QUALIFICATION CREATION
    // =========================================================

    @Test
    void shouldCreateQualificationWithoutEvidence() {
        ProviderProfile profile = providerProfile();
        mockProviderProfile(profile);

        CreateQualificationRequest request =
                new CreateQualificationRequest(
                        " B.Sc. Computer Engineering ",
                        " University of Abuja ",
                        " Computer Engineering ",
                        LocalDate.of(2020, 6, 15),
                        null
                );

        when(qualificationRepository.save(
                any(ProviderQualification.class)
        )).thenAnswer(invocation -> invocation.getArgument(0));

        OwnerQualificationResponse response =
                service.createQualification(jwt, request);

        assertNotNull(response);
        assertEquals(
                "B.Sc. Computer Engineering",
                response.title()
        );
        assertEquals(
                "University of Abuja",
                response.institution()
        );
        assertEquals(
                "Computer Engineering",
                response.fieldOfStudy()
        );
        assertEquals(
                CredentialVerificationStatus.NOT_SUBMITTED,
                response.verificationStatus()
        );

        verify(qualificationRepository)
                .save(any(ProviderQualification.class));

        verify(eventMapper).toCreatedEvent(
                any(ProviderQualification.class)
        );

        verify(outboxEventPublisher).publish(any());

        verifyNoInteractions(mediaValidationClient);
    }

    @Test
    void shouldCreateQualificationWithValidEvidence() {
        ProviderProfile profile = providerProfile();
        mockProviderProfile(profile);

        UUID mediaId = UUID.randomUUID();
        mockValidEvidence(mediaId);

        CreateQualificationRequest request =
                new CreateQualificationRequest(
                        "B.Sc. Computer Engineering",
                        "University of Abuja",
                        "Computer Engineering",
                        LocalDate.of(2020, 6, 15),
                        mediaId
                );

        when(qualificationRepository.save(
                any(ProviderQualification.class)
        )).thenAnswer(invocation -> invocation.getArgument(0));

        OwnerQualificationResponse response =
                service.createQualification(jwt, request);

        assertNotNull(response);
        assertEquals(
                CredentialVerificationStatus.PENDING,
                response.verificationStatus()
        );
        assertEquals(mediaId, response.evidenceMediaId());

        verify(mediaValidationClient).validateMedia(
                mediaId.toString(),
                "DOCUMENT",
                "PRIVATE",
                "Bearer test-access-token"
        );

        verify(eventMapper).toCreatedEvent(
                any(ProviderQualification.class)
        );

        verify(outboxEventPublisher).publish(any());
    }

    @Test
    void shouldRejectQualificationWithBlankTitle() {
        CreateQualificationRequest request =
                new CreateQualificationRequest(
                        " ",
                        "University of Abuja",
                        "Computer Engineering",
                        LocalDate.of(2020, 6, 15),
                        null
                );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createQualification(jwt, request)
        );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                exception.getStatusCode()
        );

        verifyNoInteractions(profileRepository);
        verifyNoInteractions(qualificationRepository);
        verifyNoInteractions(outboxEventPublisher);
    }

    @Test
    void shouldRejectQualificationWithFutureAwardDate() {
        CreateQualificationRequest request =
                new CreateQualificationRequest(
                        "B.Sc. Computer Engineering",
                        "University of Abuja",
                        "Computer Engineering",
                        LocalDate.now().plusDays(1),
                        null
                );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createQualification(jwt, request)
        );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                exception.getStatusCode()
        );

        verifyNoInteractions(profileRepository);
        verifyNoInteractions(qualificationRepository);
        verifyNoInteractions(outboxEventPublisher);
    }

    // =========================================================
    // QUALIFICATION RETRIEVAL
    // =========================================================

    @Test
    void shouldReturnOwnerQualifications() {
        ProviderProfile profile = providerProfile();
        mockProviderProfile(profile);

        ProviderQualification qualification =
                qualification(
                        profile,
                        UUID.randomUUID(),
                        null
                );

        when(qualificationRepository
                .findByProviderProfileIdOrderByCreatedAtDesc(
                        providerProfileId
                )).thenReturn(List.of(qualification));

        List<OwnerQualificationResponse> responses =
                service.getMyQualifications(jwt);

        assertEquals(1, responses.size());

        assertEquals(
                qualification.getTitle(),
                responses.get(0).title()
        );

        assertEquals(
                qualification.getId(),
                responses.get(0).id()
        );

        verify(qualificationRepository)
                .findByProviderProfileIdOrderByCreatedAtDesc(
                        providerProfileId
                );
    }

    @Test
    void shouldReturnOnlyVerifiedPublicQualifications() {
        ProviderProfile profile = providerProfile();

        ProviderQualification verified =
                qualification(
                        profile,
                        UUID.randomUUID(),
                        UUID.randomUUID()
                );

        verified.markVerified();

        ProviderQualification pending =
                qualification(
                        profile,
                        UUID.randomUUID(),
                        UUID.randomUUID()
                );

        when(profileRepository.existsById(providerProfileId))
                .thenReturn(true);

        when(qualificationRepository
                .findByProviderProfileIdOrderByCreatedAtDesc(
                        providerProfileId
                )).thenReturn(List.of(verified, pending));

        List<PublicQualificationResponse> responses =
                service.getPublicQualifications(providerProfileId);

        assertEquals(1, responses.size());

        assertEquals(
                verified.getTitle(),
                responses.get(0).title()
        );

        verify(profileRepository).existsById(providerProfileId);
    }

    @Test
    void shouldReturnEmptyPublicQualificationsWhenNoneAreVerified() {
        ProviderProfile profile = providerProfile();

        ProviderQualification pending =
                qualification(
                        profile,
                        UUID.randomUUID(),
                        UUID.randomUUID()
                );

        when(profileRepository.existsById(providerProfileId))
                .thenReturn(true);

        when(qualificationRepository
                .findByProviderProfileIdOrderByCreatedAtDesc(
                        providerProfileId
                )).thenReturn(List.of(pending));

        List<PublicQualificationResponse> responses =
                service.getPublicQualifications(providerProfileId);

        assertTrue(responses.isEmpty());
    }

    @Test
    void shouldRejectPublicQualificationLookupForUnknownProvider() {
        when(profileRepository.existsById(providerProfileId))
                .thenReturn(false);

        assertThrows(
                ProviderProfileNotFoundException.class,
                () -> service.getPublicQualifications(providerProfileId)
        );

        verifyNoInteractions(qualificationRepository);
    }

    // =========================================================
    // QUALIFICATION UPDATE
    // =========================================================

    @Test
    void shouldUpdateOwnedQualificationAndPublishEvent() {
        ProviderProfile profile = providerProfile();

        UUID qualificationId = UUID.randomUUID();
        UUID mediaId = UUID.randomUUID();

        mockProviderProfile(profile);
        mockValidEvidence(mediaId);

        ProviderQualification qualification =
                qualification(profile, qualificationId, mediaId);

        qualification.markVerified();

        when(qualificationRepository.findByIdAndProviderProfileId(
                qualificationId,
                providerProfileId
        )).thenReturn(Optional.of(qualification));

        UpdateQualificationRequest request =
                new UpdateQualificationRequest(
                        "M.Sc. Computer Engineering",
                        "University of Lagos",
                        "Software Engineering",
                        LocalDate.of(2023, 6, 15),
                        mediaId
                );

        OwnerQualificationResponse response =
                service.updateQualification(
                        jwt,
                        qualificationId,
                        request
                );

        assertEquals(
                "M.Sc. Computer Engineering",
                response.title()
        );

        assertEquals(
                "University of Lagos",
                response.institution()
        );

        assertEquals(
                "Software Engineering",
                response.fieldOfStudy()
        );

        assertEquals(
                CredentialVerificationStatus.PENDING,
                response.verificationStatus()
        );

        verify(eventMapper).toUpdatedEvent(qualification);
        verify(outboxEventPublisher).publish(any());
    }

    @Test
    void shouldResetQualificationToNotSubmittedWhenEvidenceIsRemoved() {
        ProviderProfile profile = providerProfile();

        UUID qualificationId = UUID.randomUUID();
        UUID existingMediaId = UUID.randomUUID();

        mockProviderProfile(profile);

        ProviderQualification qualification =
                qualification(
                        profile,
                        qualificationId,
                        existingMediaId
                );

        qualification.markVerified();

        when(qualificationRepository.findByIdAndProviderProfileId(
                qualificationId,
                providerProfileId
        )).thenReturn(Optional.of(qualification));

        UpdateQualificationRequest request =
                new UpdateQualificationRequest(
                        "B.Sc. Computer Engineering",
                        "University of Abuja",
                        "Computer Engineering",
                        LocalDate.of(2020, 6, 15),
                        null
                );

        OwnerQualificationResponse response =
                service.updateQualification(
                        jwt,
                        qualificationId,
                        request
                );

        assertNull(qualification.getEvidenceMediaId());

        assertEquals(
                CredentialVerificationStatus.NOT_SUBMITTED,
                qualification.getVerificationStatus()
        );

        assertEquals(
                CredentialVerificationStatus.NOT_SUBMITTED,
                response.verificationStatus()
        );

        verifyNoInteractions(mediaValidationClient);

        verify(eventMapper).toUpdatedEvent(qualification);
        verify(outboxEventPublisher).publish(any());
    }

    @Test
    void shouldRejectQualificationUpdateWhenCredentialDoesNotExistForProvider() {
        ProviderProfile profile = providerProfile();
        mockProviderProfile(profile);

        UUID qualificationId = UUID.randomUUID();

        when(qualificationRepository.findByIdAndProviderProfileId(
                qualificationId,
                providerProfileId
        )).thenReturn(Optional.empty());

        UpdateQualificationRequest request =
                new UpdateQualificationRequest(
                        "B.Sc. Computer Engineering",
                        "University of Abuja",
                        "Computer Engineering",
                        LocalDate.of(2020, 6, 15),
                        null
                );

        assertThrows(
                CredentialNotFoundException.class,
                () -> service.updateQualification(
                        jwt,
                        qualificationId,
                        request
                )
        );

        verifyNoInteractions(mediaValidationClient);
        verifyNoInteractions(eventMapper);
        verifyNoInteractions(outboxEventPublisher);
    }

    // =========================================================
    // QUALIFICATION DELETION
    // =========================================================

    @Test
    void shouldDeleteOwnedQualificationAndPublishEvent() {
        ProviderProfile profile = providerProfile();
        mockProviderProfile(profile);

        UUID qualificationId = UUID.randomUUID();

        ProviderQualification qualification =
                qualification(
                        profile,
                        qualificationId,
                        null
                );

        when(qualificationRepository.findByIdAndProviderProfileId(
                qualificationId,
                providerProfileId
        )).thenReturn(Optional.of(qualification));

        service.deleteQualification(jwt, qualificationId);

        verify(eventMapper).toDeletedEvent(qualification);
        verify(outboxEventPublisher).publish(any());
        verify(qualificationRepository).delete(qualification);
    }

    @Test
    void shouldNotDeleteQualificationThatDoesNotBelongToProvider() {
        ProviderProfile profile = providerProfile();
        mockProviderProfile(profile);

        UUID qualificationId = UUID.randomUUID();

        when(qualificationRepository.findByIdAndProviderProfileId(
                qualificationId,
                providerProfileId
        )).thenReturn(Optional.empty());

        assertThrows(
                CredentialNotFoundException.class,
                () -> service.deleteQualification(jwt, qualificationId)
        );

        verify(qualificationRepository, never())
                .delete(any(ProviderQualification.class));

        verifyNoInteractions(eventMapper);
        verifyNoInteractions(outboxEventPublisher);
    }

    // =========================================================
    // CERTIFICATION CREATION
    // =========================================================

    @Test
    void shouldCreateCertificationWithoutEvidence() {
        ProviderProfile profile = providerProfile();
        mockProviderProfile(profile);

        CreateCertificationRequest request =
                new CreateCertificationRequest(
                        " AWS Solutions Architect ",
                        " Amazon Web Services ",
                        " AWS-12345 ",
                        LocalDate.of(2023, 5, 10),
                        LocalDate.of(2027, 5, 10),
                        null
                );

        when(certificationRepository.save(
                any(ProviderCertification.class)
        )).thenAnswer(invocation -> invocation.getArgument(0));

        OwnerCertificationResponse response =
                service.createCertification(jwt, request);

        assertNotNull(response);

        assertEquals(
                "AWS Solutions Architect",
                response.name()
        );

        assertEquals(
                "Amazon Web Services",
                response.issuingOrganization()
        );

        assertEquals(
                "AWS-12345",
                response.certificateNumber()
        );

        assertEquals(
                CredentialVerificationStatus.NOT_SUBMITTED,
                response.verificationStatus()
        );

        verify(eventMapper).toCreatedEvent(
                any(ProviderCertification.class)
        );

        verify(outboxEventPublisher).publish(any());

        verifyNoInteractions(mediaValidationClient);
    }

    @Test
    void shouldCreateCertificationWithValidEvidence() {
        ProviderProfile profile = providerProfile();
        mockProviderProfile(profile);

        UUID mediaId = UUID.randomUUID();
        mockValidEvidence(mediaId);

        CreateCertificationRequest request =
                new CreateCertificationRequest(
                        "AWS Solutions Architect",
                        "Amazon Web Services",
                        "AWS-12345",
                        LocalDate.of(2023, 5, 10),
                        LocalDate.of(2027, 5, 10),
                        mediaId
                );

        when(certificationRepository.save(
                any(ProviderCertification.class)
        )).thenAnswer(invocation -> invocation.getArgument(0));

        OwnerCertificationResponse response =
                service.createCertification(jwt, request);

        assertNotNull(response);

        assertEquals(
                CredentialVerificationStatus.PENDING,
                response.verificationStatus()
        );

        assertEquals(mediaId, response.evidenceMediaId());

        verify(mediaValidationClient).validateMedia(
                mediaId.toString(),
                "DOCUMENT",
                "PRIVATE",
                "Bearer test-access-token"
        );

        verify(eventMapper).toCreatedEvent(
                any(ProviderCertification.class)
        );

        verify(outboxEventPublisher).publish(any());
    }

    @Test
    void shouldRejectCertificationWithBlankName() {
        CreateCertificationRequest request =
                new CreateCertificationRequest(
                        " ",
                        "Amazon Web Services",
                        "AWS-12345",
                        LocalDate.of(2023, 5, 10),
                        LocalDate.of(2027, 5, 10),
                        null
                );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createCertification(jwt, request)
        );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                exception.getStatusCode()
        );

        verifyNoInteractions(profileRepository);
        verifyNoInteractions(certificationRepository);
        verifyNoInteractions(outboxEventPublisher);
    }

    @Test
    void shouldRejectCertificationWithFutureIssueDate() {
        CreateCertificationRequest request =
                new CreateCertificationRequest(
                        "AWS Solutions Architect",
                        "Amazon Web Services",
                        "AWS-12345",
                        LocalDate.now().plusDays(1),
                        LocalDate.now().plusYears(2),
                        null
                );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createCertification(jwt, request)
        );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                exception.getStatusCode()
        );

        verifyNoInteractions(profileRepository);
        verifyNoInteractions(certificationRepository);
        verifyNoInteractions(outboxEventPublisher);
    }

    @Test
    void shouldRejectCertificationWhenExpiryDateIsBeforeIssueDate() {
        CreateCertificationRequest request =
                new CreateCertificationRequest(
                        "AWS Solutions Architect",
                        "Amazon Web Services",
                        "AWS-12345",
                        LocalDate.of(2023, 5, 10),
                        LocalDate.of(2022, 5, 10),
                        null
                );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createCertification(jwt, request)
        );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                exception.getStatusCode()
        );

        verifyNoInteractions(profileRepository);
        verifyNoInteractions(certificationRepository);
        verifyNoInteractions(outboxEventPublisher);
    }

    // =========================================================
    // CERTIFICATION RETRIEVAL
    // =========================================================

    @Test
    void shouldReturnOwnerCertifications() {
        ProviderProfile profile = providerProfile();
        mockProviderProfile(profile);

        ProviderCertification certification =
                certification(
                        profile,
                        UUID.randomUUID(),
                        null
                );

        when(certificationRepository
                .findByProviderProfileIdOrderByCreatedAtDesc(
                        providerProfileId
                )).thenReturn(List.of(certification));

        List<OwnerCertificationResponse> responses =
                service.getMyCertifications(jwt);

        assertEquals(1, responses.size());

        assertEquals(
                certification.getName(),
                responses.get(0).name()
        );

        assertEquals(
                certification.getId(),
                responses.get(0).id()
        );
    }

    @Test
    void shouldReturnOnlyVerifiedPublicCertifications() {
        ProviderProfile profile = providerProfile();

        ProviderCertification verified =
                certification(
                        profile,
                        UUID.randomUUID(),
                        UUID.randomUUID()
                );

        verified.markVerified();

        ProviderCertification pending =
                certification(
                        profile,
                        UUID.randomUUID(),
                        UUID.randomUUID()
                );

        when(profileRepository.existsById(providerProfileId))
                .thenReturn(true);

        when(certificationRepository
                .findByProviderProfileIdOrderByCreatedAtDesc(
                        providerProfileId
                )).thenReturn(List.of(verified, pending));

        List<PublicCertificationResponse> responses =
                service.getPublicCertifications(providerProfileId);

        assertEquals(1, responses.size());

        assertEquals(
                verified.getName(),
                responses.get(0).name()
        );

        verify(profileRepository).existsById(providerProfileId);
    }

    @Test
    void shouldReturnEmptyPublicCertificationsWhenNoneAreVerified() {
        ProviderProfile profile = providerProfile();

        ProviderCertification pending =
                certification(
                        profile,
                        UUID.randomUUID(),
                        UUID.randomUUID()
                );

        when(profileRepository.existsById(providerProfileId))
                .thenReturn(true);

        when(certificationRepository
                .findByProviderProfileIdOrderByCreatedAtDesc(
                        providerProfileId
                )).thenReturn(List.of(pending));

        List<PublicCertificationResponse> responses =
                service.getPublicCertifications(providerProfileId);

        assertTrue(responses.isEmpty());
    }

    @Test
    void shouldRejectPublicCertificationLookupForUnknownProvider() {
        when(profileRepository.existsById(providerProfileId))
                .thenReturn(false);

        assertThrows(
                ProviderProfileNotFoundException.class,
                () -> service.getPublicCertifications(providerProfileId)
        );

        verifyNoInteractions(certificationRepository);
    }

    // =========================================================
    // CERTIFICATION UPDATE
    // =========================================================

    @Test
    void shouldUpdateOwnedCertificationAndPublishEvent() {
        ProviderProfile profile = providerProfile();

        UUID certificationId = UUID.randomUUID();
        UUID mediaId = UUID.randomUUID();

        mockProviderProfile(profile);
        mockValidEvidence(mediaId);

        ProviderCertification certification =
                certification(profile, certificationId, mediaId);

        certification.markVerified();

        when(certificationRepository.findByIdAndProviderProfileId(
                certificationId,
                providerProfileId
        )).thenReturn(Optional.of(certification));

        UpdateCertificationRequest request =
                new UpdateCertificationRequest(
                        "AWS Advanced Solutions Architect",
                        "Amazon Web Services",
                        "AWS-67890",
                        LocalDate.of(2024, 5, 10),
                        LocalDate.of(2028, 5, 10),
                        mediaId
                );

        OwnerCertificationResponse response =
                service.updateCertification(
                        jwt,
                        certificationId,
                        request
                );

        assertEquals(
                "AWS Advanced Solutions Architect",
                response.name()
        );

        assertEquals(
                "AWS-67890",
                response.certificateNumber()
        );

        assertEquals(
                CredentialVerificationStatus.PENDING,
                response.verificationStatus()
        );

        verify(eventMapper).toUpdatedEvent(certification);
        verify(outboxEventPublisher).publish(any());
    }

    @Test
    void shouldResetCertificationToNotSubmittedWhenEvidenceIsRemoved() {
        ProviderProfile profile = providerProfile();

        UUID certificationId = UUID.randomUUID();
        UUID existingMediaId = UUID.randomUUID();

        mockProviderProfile(profile);

        ProviderCertification certification =
                certification(
                        profile,
                        certificationId,
                        existingMediaId
                );

        certification.markVerified();

        when(certificationRepository.findByIdAndProviderProfileId(
                certificationId,
                providerProfileId
        )).thenReturn(Optional.of(certification));

        UpdateCertificationRequest request =
                new UpdateCertificationRequest(
                        "AWS Solutions Architect",
                        "Amazon Web Services",
                        "AWS-12345",
                        LocalDate.of(2023, 5, 10),
                        LocalDate.of(2027, 5, 10),
                        null
                );

        OwnerCertificationResponse response =
                service.updateCertification(
                        jwt,
                        certificationId,
                        request
                );

        assertNull(certification.getEvidenceMediaId());

        assertEquals(
                CredentialVerificationStatus.NOT_SUBMITTED,
                certification.getVerificationStatus()
        );

        assertEquals(
                CredentialVerificationStatus.NOT_SUBMITTED,
                response.verificationStatus()
        );

        verifyNoInteractions(mediaValidationClient);

        verify(eventMapper).toUpdatedEvent(certification);
        verify(outboxEventPublisher).publish(any());
    }

    @Test
    void shouldRejectCertificationUpdateWhenCredentialDoesNotExistForProvider() {
        ProviderProfile profile = providerProfile();
        mockProviderProfile(profile);

        UUID certificationId = UUID.randomUUID();

        when(certificationRepository.findByIdAndProviderProfileId(
                certificationId,
                providerProfileId
        )).thenReturn(Optional.empty());

        UpdateCertificationRequest request =
                new UpdateCertificationRequest(
                        "AWS Solutions Architect",
                        "Amazon Web Services",
                        "AWS-12345",
                        LocalDate.of(2023, 5, 10),
                        LocalDate.of(2027, 5, 10),
                        null
                );

        assertThrows(
                CredentialNotFoundException.class,
                () -> service.updateCertification(
                        jwt,
                        certificationId,
                        request
                )
        );

        verifyNoInteractions(mediaValidationClient);
        verifyNoInteractions(eventMapper);
        verifyNoInteractions(outboxEventPublisher);
    }

    // =========================================================
    // CERTIFICATION DELETION
    // =========================================================

    @Test
    void shouldDeleteOwnedCertificationAndPublishEvent() {
        ProviderProfile profile = providerProfile();
        mockProviderProfile(profile);

        UUID certificationId = UUID.randomUUID();

        ProviderCertification certification =
                certification(
                        profile,
                        certificationId,
                        null
                );

        when(certificationRepository.findByIdAndProviderProfileId(
                certificationId,
                providerProfileId
        )).thenReturn(Optional.of(certification));

        service.deleteCertification(jwt, certificationId);

        verify(eventMapper).toDeletedEvent(certification);
        verify(outboxEventPublisher).publish(any());
        verify(certificationRepository).delete(certification);
    }

    @Test
    void shouldNotDeleteCertificationThatDoesNotBelongToProvider() {
        ProviderProfile profile = providerProfile();
        mockProviderProfile(profile);

        UUID certificationId = UUID.randomUUID();

        when(certificationRepository.findByIdAndProviderProfileId(
                certificationId,
                providerProfileId
        )).thenReturn(Optional.empty());

        assertThrows(
                CredentialNotFoundException.class,
                () -> service.deleteCertification(jwt, certificationId)
        );

        verify(certificationRepository, never())
                .delete(any(ProviderCertification.class));

        verifyNoInteractions(eventMapper);
        verifyNoInteractions(outboxEventPublisher);
    }

    // =========================================================
    // MEDIA VALIDATION
    // =========================================================

    @Test
    void shouldRejectEvidenceWhenMediaServiceReturnsInvalidResponse() {
        ProviderProfile profile = providerProfile();
        mockProviderProfile(profile);

        UUID mediaId = UUID.randomUUID();

        when(mediaValidationClient.validateMedia(
                mediaId.toString(),
                "DOCUMENT",
                "PRIVATE",
                "Bearer test-access-token"
        )).thenReturn(
                new MediaValidationApiResponse(
                        true,
                        new MediaValidationData(
                                mediaId.toString(),
                                "DOCUMENT",
                                "PRIVATE",
                                false
                        ),
                        null
                )
        );

        CreateQualificationRequest request =
                new CreateQualificationRequest(
                        "B.Sc. Computer Engineering",
                        "University of Abuja",
                        "Computer Engineering",
                        LocalDate.of(2020, 6, 15),
                        mediaId
                );

        assertThrows(
                MediaValidationException.class,
                () -> service.createQualification(jwt, request)
        );

        verifyNoInteractions(qualificationRepository);
        verifyNoInteractions(eventMapper);
        verifyNoInteractions(outboxEventPublisher);
    }

    @Test
    void shouldRejectEvidenceWhenMediaTypeOrVisibilityIsIncorrect() {
        ProviderProfile profile = providerProfile();
        mockProviderProfile(profile);

        UUID mediaId = UUID.randomUUID();

        when(mediaValidationClient.validateMedia(
                mediaId.toString(),
                "DOCUMENT",
                "PRIVATE",
                "Bearer test-access-token"
        )).thenReturn(
                new MediaValidationApiResponse(
                        true,
                        new MediaValidationData(
                                mediaId.toString(),
                                "PROFILE_PHOTO",
                                "PUBLIC",
                                true
                        ),
                        null
                )
        );

        CreateCertificationRequest request =
                new CreateCertificationRequest(
                        "AWS Solutions Architect",
                        "Amazon Web Services",
                        "AWS-12345",
                        LocalDate.of(2023, 5, 10),
                        LocalDate.of(2027, 5, 10),
                        mediaId
                );

        assertThrows(
                MediaValidationException.class,
                () -> service.createCertification(jwt, request)
        );

        verifyNoInteractions(certificationRepository);
        verifyNoInteractions(eventMapper);
        verifyNoInteractions(outboxEventPublisher);
    }

    @Test
    void shouldRejectEvidenceWhenMediaServiceReturnsNullResponse() {
        ProviderProfile profile = providerProfile();
        mockProviderProfile(profile);

        UUID mediaId = UUID.randomUUID();

        when(mediaValidationClient.validateMedia(
                mediaId.toString(),
                "DOCUMENT",
                "PRIVATE",
                "Bearer test-access-token"
        )).thenReturn(null);

        CreateQualificationRequest request =
                new CreateQualificationRequest(
                        "B.Sc. Computer Engineering",
                        "University of Abuja",
                        "Computer Engineering",
                        LocalDate.of(2020, 6, 15),
                        mediaId
                );

        assertThrows(
                MediaValidationException.class,
                () -> service.createQualification(jwt, request)
        );

        verifyNoInteractions(qualificationRepository);
        verifyNoInteractions(outboxEventPublisher);
    }

    // =========================================================
    // PROVIDER PROFILE VALIDATION
    // =========================================================

    @Test
    void shouldRejectCredentialCreationWhenProviderProfileDoesNotExist() {
        when(profileRepository.findByAuthUserId(authUserId.toString()))
                .thenReturn(Optional.empty());

        CreateQualificationRequest request =
                new CreateQualificationRequest(
                        "B.Sc. Computer Engineering",
                        "University of Abuja",
                        "Computer Engineering",
                        LocalDate.of(2020, 6, 15),
                        null
                );

        assertThrows(
                ProviderProfileNotFoundException.class,
                () -> service.createQualification(jwt, request)
        );

        verifyNoInteractions(qualificationRepository);
        verifyNoInteractions(eventMapper);
        verifyNoInteractions(outboxEventPublisher);
    }
}
