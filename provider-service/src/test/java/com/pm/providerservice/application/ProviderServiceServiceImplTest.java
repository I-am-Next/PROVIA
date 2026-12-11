
package com.pm.providerservice.application;

import com.pm.providerservice.api.dto.request.CreateProviderServiceRequest;
import com.pm.providerservice.api.dto.request.UpdateProviderServiceRequest;
import com.pm.providerservice.api.dto.response.ProviderServiceDetailsResponse;
import com.pm.providerservice.api.dto.response.ProviderServiceEligibilityResponse;
import com.pm.providerservice.api.dto.response.ProviderServiceResponse;
import com.pm.providerservice.application.mapper.ProviderServiceEventMapper;
import com.pm.providerservice.application.ports.OutboxDomainEventPublisher;
import com.pm.providerservice.application.service.ProviderServiceEligibilityService;
import com.pm.providerservice.application.service.impl.ProviderServiceServiceImpl;
import com.pm.providerservice.client.CatalogClient;
import com.pm.providerservice.client.dto.ApiResponse;
import com.pm.providerservice.client.dto.CatalogServiceItemResponse;
import com.pm.providerservice.domain.ProviderProfile;
import com.pm.providerservice.domain.ProviderService;
import com.pm.providerservice.domain.ProviderVerification;
import com.pm.providerservice.domain.ProviderVerificationStatus;
import com.pm.providerservice.exception.DuplicateProviderServiceException;
import com.pm.providerservice.exception.ProviderServiceOwnershipException;
import com.pm.providerservice.repository.ProviderProfileRepository;
import com.pm.providerservice.repository.ProviderServiceRepository;
import com.pm.providerservice.repository.ProviderVerificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProviderServiceServiceImplTest {

    @Mock
    private ProviderServiceRepository repository;

    @Mock
    private ProviderProfileRepository profileRepository;

    @Mock
    private ProviderVerificationRepository verificationRepository;

    @Mock
    private ProviderServiceEligibilityService eligibilityService;

    @Mock
    private CatalogClient catalogClient;

    @Mock
    private ProviderServiceEventMapper eventMapper;

    @Mock
    private OutboxDomainEventPublisher outboxPublisher;

    private ProviderServiceServiceImpl service;

    private UUID authUserId;
    private UUID providerProfileId;
    private UUID serviceItemId;
    private UUID skillA;
    private UUID skillB;

    private Jwt jwt;

    @BeforeEach
    void setUp() {

        authUserId = UUID.randomUUID();
        providerProfileId = UUID.randomUUID();
        serviceItemId = UUID.randomUUID();
        skillA = UUID.randomUUID();
        skillB = UUID.randomUUID();

        jwt = Jwt.withTokenValue("test-token")
                .subject(authUserId.toString())
                .claim("email", "provider@example.com")
                .header("alg", "none")
                .build();

        /*
         * Explicit constructor injection keeps this test aligned
         * with the updated ProviderServiceServiceImpl constructor.
         */
        service = new ProviderServiceServiceImpl(
                repository,
                profileRepository,
                catalogClient,
                eventMapper,
                outboxPublisher,
                verificationRepository,
                eligibilityService
        );
    }

    private ProviderProfile providerProfile() {

        ProviderProfile profile = new ProviderProfile(
                authUserId.toString(),
                "Emmanuel Services",
                "Plumbing",
                "provider@example.com"
        );

        ReflectionTestUtils.setField(
                profile,
                "id",
                providerProfileId
        );

        return profile;
    }

    private CatalogServiceItemResponse catalogService() {

        return new CatalogServiceItemResponse(
                serviceItemId,
                "Pipe Repair",
                "Professional pipe repair",
                UUID.randomUUID(),
                "Plumbing",
                true
        );
    }

    private void mockCatalogLookup() {

        when(catalogClient.getServiceById(serviceItemId))
                .thenReturn(
                        new ApiResponse<>(
                                true,
                                catalogService(),
                                null
                        )
                );
    }

    private ProviderServiceEligibilityResponse eligibleResponse(
            String rule,
            List<UUID> required,
            List<UUID> verified,
            List<UUID> missing
    ) {
        return new ProviderServiceEligibilityResponse(
                providerProfileId,
                serviceItemId,
                true,
                true,
                true,
                true,
                rule,
                required,
                verified,
                missing,
                "Provider is eligible for this service"
        );
    }

    private ProviderServiceEligibilityResponse ineligibleResponse(
            String reason,
            String rule,
            List<UUID> required,
            List<UUID> verified,
            List<UUID> missing
    ) {
        return new ProviderServiceEligibilityResponse(
                providerProfileId,
                serviceItemId,
                true,
                true,
                true,
                false,
                rule,
                required,
                verified,
                missing,
                reason
        );
    }

    private ProviderVerification verificationWithStatus(
            ProviderProfile profile,
            ProviderVerificationStatus status
    ) {

        ProviderVerification verification =
                (ProviderVerification) ReflectionTestUtils.invokeMethod(
                        ProviderVerification.class,
                        "submit",
                        profile,
                        "identity-document-id",
                        "proof-of-address-id"
                );

        /*
         * Set the status directly for isolated service-details tests.
         * Domain transition behaviour belongs in ProviderVerification tests.
         */
        ReflectionTestUtils.setField(
                verification,
                "status",
                status
        );

        ReflectionTestUtils.setField(
                verification,
                "submittedAt",
                Instant.now()
        );

        return verification;
    }

    private void mockActiveServiceDetails(
            ProviderService providerService,
            ProviderProfile profile,
            ProviderServiceEligibilityResponse eligibility
    ) {

        when(repository.findById(providerService.getId()))
                .thenReturn(Optional.of(providerService));

        when(profileRepository.findById(providerProfileId))
                .thenReturn(Optional.of(profile));

        mockCatalogLookup();

        when(eligibilityService.checkEligibility(
                providerProfileId,
                serviceItemId
        )).thenReturn(eligibility);
    }

    // =========================================================
    // CREATE SERVICE
    // =========================================================

    @Test
    void shouldCreateProviderService() {

        ProviderProfile profile = providerProfile();

        CreateProviderServiceRequest request =
                new CreateProviderServiceRequest(
                        serviceItemId,
                        new BigDecimal("25000.00")
                );

        ProviderService saved =
                new ProviderService(
                        providerProfileId,
                        serviceItemId,
                        request.price()
                );

        when(profileRepository.findByAuthUserId(
                authUserId.toString()
        )).thenReturn(Optional.of(profile));

        mockCatalogLookup();

        when(repository.existsByProviderProfileIdAndServiceItemId(
                providerProfileId,
                serviceItemId
        )).thenReturn(false);

        when(repository.save(any(ProviderService.class)))
                .thenReturn(saved);

        ProviderServiceResponse response =
                service.createService(jwt, request);

        assertNotNull(response);
        assertEquals(serviceItemId, response.serviceItemId());
        assertEquals(
                new BigDecimal("25000.00"),
                response.price()
        );
        assertTrue(response.active());

        verify(repository).save(any(ProviderService.class));
    }

    @Test
    void shouldRejectDuplicateProviderService() {

        ProviderProfile profile = providerProfile();

        CreateProviderServiceRequest request =
                new CreateProviderServiceRequest(
                        serviceItemId,
                        new BigDecimal("25000.00")
                );

        when(profileRepository.findByAuthUserId(
                authUserId.toString()
        )).thenReturn(Optional.of(profile));

        mockCatalogLookup();

        when(repository.existsByProviderProfileIdAndServiceItemId(
                providerProfileId,
                serviceItemId
        )).thenReturn(true);

        assertThrows(
                DuplicateProviderServiceException.class,
                () -> service.createService(jwt, request)
        );

        verify(repository, never()).save(any(ProviderService.class));
    }

    // =========================================================
    // UPDATE SERVICE
    // =========================================================

    @Test
    void shouldUpdateOwnedProviderService() {

        ProviderProfile profile = providerProfile();

        ProviderService providerService =
                new ProviderService(
                        providerProfileId,
                        serviceItemId,
                        new BigDecimal("20000.00")
                );

        UpdateProviderServiceRequest request =
                new UpdateProviderServiceRequest(
                        new BigDecimal("30000.00")
                );

        when(profileRepository.findByAuthUserId(
                authUserId.toString()
        )).thenReturn(Optional.of(profile));

        when(repository.findById(
                providerService.getId()
        )).thenReturn(Optional.of(providerService));

        mockCatalogLookup();

        ProviderServiceResponse response =
                service.updateService(
                        jwt,
                        providerService.getId(),
                        request
                );

        assertEquals(
                new BigDecimal("30000.00"),
                providerService.getPrice()
        );

        assertEquals(
                new BigDecimal("30000.00"),
                response.price()
        );

        verify(eventMapper).toUpdatedEvent(providerService);
        verify(outboxPublisher).publish(any());
    }

    @Test
    void shouldRejectUpdateWhenProviderDoesNotOwnService() {

        ProviderProfile profile = providerProfile();

        ProviderService providerService =
                new ProviderService(
                        UUID.randomUUID(),
                        serviceItemId,
                        new BigDecimal("20000.00")
                );

        when(profileRepository.findByAuthUserId(
                authUserId.toString()
        )).thenReturn(Optional.of(profile));

        when(repository.findById(
                providerService.getId()
        )).thenReturn(Optional.of(providerService));

        assertThrows(
                ProviderServiceOwnershipException.class,
                () -> service.updateService(
                        jwt,
                        providerService.getId(),
                        new UpdateProviderServiceRequest(
                                new BigDecimal("30000.00")
                        )
                )
        );

        verify(outboxPublisher, never()).publish(any());
    }

    // =========================================================
    // TOGGLE SERVICE
    // =========================================================

    @Test
    void shouldToggleOwnedProviderService() {

        ProviderProfile profile = providerProfile();

        ProviderService providerService =
                new ProviderService(
                        providerProfileId,
                        serviceItemId,
                        new BigDecimal("20000.00")
                );

        when(profileRepository.findByAuthUserId(
                authUserId.toString()
        )).thenReturn(Optional.of(profile));

        when(repository.findById(
                providerService.getId()
        )).thenReturn(Optional.of(providerService));

        mockCatalogLookup();

        assertTrue(providerService.isActive());

        ProviderServiceResponse response =
                service.toggleActive(
                        jwt,
                        providerService.getId()
                );

        assertFalse(providerService.isActive());
        assertFalse(response.active());

        verify(eventMapper).toUpdatedEvent(providerService);
        verify(outboxPublisher).publish(any());
    }

    // =========================================================
    // DELETE SERVICE
    // =========================================================

    @Test
    void shouldDeleteOwnedProviderService() {

        ProviderProfile profile = providerProfile();

        ProviderService providerService =
                new ProviderService(
                        providerProfileId,
                        serviceItemId,
                        new BigDecimal("20000.00")
                );

        when(profileRepository.findByAuthUserId(
                authUserId.toString()
        )).thenReturn(Optional.of(profile));

        when(repository.findById(
                providerService.getId()
        )).thenReturn(Optional.of(providerService));

        service.deleteService(
                jwt,
                providerService.getId()
        );

        verify(repository).delete(providerService);
        verify(eventMapper).toDeletedEvent(providerService);
        verify(outboxPublisher).publish(any());
    }

    // =========================================================
    // PUBLIC PROVIDER SERVICES
    // =========================================================

    @Test
    void shouldReturnOnlyActivePublicProviderServices() {

        ProviderService activeService =
                new ProviderService(
                        providerProfileId,
                        serviceItemId,
                        new BigDecimal("20000.00")
                );

        when(repository
                .findByProviderProfileIdAndActiveTrueOrderByCreatedAtDesc(
                        providerProfileId
                ))
                .thenReturn(List.of(activeService));

        mockCatalogLookup();

        List<ProviderServiceResponse> result =
                service.getProviderServices(providerProfileId);

        assertEquals(1, result.size());
        assertTrue(result.get(0).active());

        verify(repository)
                .findByProviderProfileIdAndActiveTrueOrderByCreatedAtDesc(
                        providerProfileId
                );

        verify(repository, never())
                .findByProviderProfileIdOrderByCreatedAtDesc(
                        providerProfileId
                );
    }

    // =========================================================
    // PROVIDER DASHBOARD SERVICES
    // =========================================================

    @Test
    void shouldReturnActiveAndInactiveServicesOnProviderDashboard() {

        ProviderProfile profile = providerProfile();

        ProviderService activeService =
                new ProviderService(
                        providerProfileId,
                        serviceItemId,
                        new BigDecimal("20000.00")
                );

        ProviderService inactiveService =
                new ProviderService(
                        providerProfileId,
                        serviceItemId,
                        new BigDecimal("30000.00")
                );

        inactiveService.toggle();

        when(profileRepository.findByAuthUserId(
                authUserId.toString()
        )).thenReturn(Optional.of(profile));

        when(repository.findByProviderProfileIdOrderByCreatedAtDesc(
                providerProfileId
        )).thenReturn(List.of(activeService, inactiveService));

        mockCatalogLookup();

        List<ProviderServiceResponse> result =
                service.getMyServices(jwt);

        assertEquals(2, result.size());
        assertTrue(result.get(0).active());
        assertFalse(result.get(1).active());

        verify(repository)
                .findByProviderProfileIdOrderByCreatedAtDesc(
                        providerProfileId
                );
    }

    // =========================================================
    // SERVICE DETAILS
    // =========================================================

    @Test
    void shouldReturnActiveServiceDetailsWithEligibilityInformation() {

        ProviderService providerService =
                new ProviderService(
                        providerProfileId,
                        serviceItemId,
                        new BigDecimal("20000.00")
                );

        ProviderProfile profile = providerProfile();
        profile.verify();

        when(repository.findById(providerService.getId()))
                .thenReturn(Optional.of(providerService));

        when(profileRepository.findById(providerProfileId))
                .thenReturn(Optional.of(profile));

        when(verificationRepository
                .findFirstByProviderProfile_IdOrderBySubmittedAtDesc(
                        providerProfileId
                )).thenReturn(Optional.empty());

        mockCatalogLookup();

        when(eligibilityService.checkEligibility(
                providerProfileId,
                serviceItemId
        )).thenReturn(
                eligibleResponse(
                        "ALL",
                        List.of(skillA, skillB),
                        List.of(skillA, skillB),
                        List.of()
                )
        );

        ProviderServiceDetailsResponse response =
                service.getService(providerService.getId());

        assertNotNull(response);
        assertEquals(providerService.getId(), response.id());
        assertEquals(serviceItemId, response.serviceItemId());
        assertEquals("Pipe Repair", response.serviceName());
        assertEquals(
                new BigDecimal("20000.00"),
                response.price()
        );

        assertTrue(response.active());
        assertTrue(response.acceptingBookings());
        assertEquals("VERIFIED", response.providerVerificationStatus());
        assertTrue(response.providerAccountActive());

        assertTrue(response.qualificationConfigured());
        assertEquals("ALL", response.qualificationRule());
        assertEquals(
                List.of(skillA, skillB),
                response.requiredSkillIds()
        );
        assertEquals(
                List.of(skillA, skillB),
                response.verifiedRequiredSkillIds()
        );
        assertTrue(response.missingSkillIds().isEmpty());
    }

    @Test
    void shouldReturnSuspendedVerificationWithoutChangingSkills() {

        ProviderService providerService =
                new ProviderService(
                        providerProfileId,
                        serviceItemId,
                        new BigDecimal("20000.00")
                );

        ProviderProfile profile = providerProfile();
        profile.verify();

        ProviderVerification suspendedVerification =
                verificationWithStatus(
                        profile,
                        ProviderVerificationStatus.SUSPENDED
                );

        when(repository.findById(providerService.getId()))
                .thenReturn(Optional.of(providerService));

        when(profileRepository.findById(providerProfileId))
                .thenReturn(Optional.of(profile));

        when(verificationRepository
                .findFirstByProviderProfile_IdOrderBySubmittedAtDesc(
                        providerProfileId
                )).thenReturn(Optional.of(suspendedVerification));

        mockCatalogLookup();

        when(eligibilityService.checkEligibility(
                providerProfileId,
                serviceItemId
        )).thenReturn(
                eligibleResponse(
                        "ANY",
                        List.of(skillA),
                        List.of(skillA),
                        List.of()
                )
        );

        ProviderServiceDetailsResponse response =
                service.getService(providerService.getId());

        assertEquals("SUSPENDED", response.providerVerificationStatus());

        assertEquals(
                "Provider identity verification is suspended during an investigation",
                response.eligibilityReason()
        );

        /*
         * The provider's skill eligibility information is preserved.
         * Identity suspension does not rewrite verified skills.
         */
        assertEquals(
                List.of(skillA),
                response.verifiedRequiredSkillIds()
        );
    }

    @Test
    void shouldReturnPendingVerificationStatus() {

        ProviderService providerService =
                new ProviderService(
                        providerProfileId,
                        serviceItemId,
                        new BigDecimal("20000.00")
                );

        ProviderProfile profile = providerProfile();

        ProviderVerification pendingVerification =
                verificationWithStatus(
                        profile,
                        ProviderVerificationStatus.PENDING_REVIEW
                );

        when(repository.findById(providerService.getId()))
                .thenReturn(Optional.of(providerService));

        when(profileRepository.findById(providerProfileId))
                .thenReturn(Optional.of(profile));

        when(verificationRepository
                .findFirstByProviderProfile_IdOrderBySubmittedAtDesc(
                        providerProfileId
                )).thenReturn(Optional.of(pendingVerification));

        mockCatalogLookup();

        when(eligibilityService.checkEligibility(
                providerProfileId,
                serviceItemId
        )).thenReturn(
                ineligibleResponse(
                        "Provider identity verification is not active",
                        "ANY",
                        List.of(skillA),
                        List.of(skillA),
                        List.of()
                )
        );

        ProviderServiceDetailsResponse response =
                service.getService(providerService.getId());

        assertEquals(
                "PENDING_REVIEW",
                response.providerVerificationStatus()
        );
    }

    @Test
    void shouldReturnRejectedVerificationStatus() {

        ProviderService providerService =
                new ProviderService(
                        providerProfileId,
                        serviceItemId,
                        new BigDecimal("20000.00")
                );

        ProviderProfile profile = providerProfile();

        ProviderVerification rejectedVerification =
                verificationWithStatus(
                        profile,
                        ProviderVerificationStatus.REJECTED
                );

        when(repository.findById(providerService.getId()))
                .thenReturn(Optional.of(providerService));

        when(profileRepository.findById(providerProfileId))
                .thenReturn(Optional.of(profile));

        when(verificationRepository
                .findFirstByProviderProfile_IdOrderBySubmittedAtDesc(
                        providerProfileId
                )).thenReturn(Optional.of(rejectedVerification));

        mockCatalogLookup();

        when(eligibilityService.checkEligibility(
                providerProfileId,
                serviceItemId
        )).thenReturn(
                ineligibleResponse(
                        "Provider identity verification is not approved",
                        "ANY",
                        List.of(skillA),
                        List.of(skillA),
                        List.of()
                )
        );

        ProviderServiceDetailsResponse response =
                service.getService(providerService.getId());

        assertEquals(
                "REJECTED",
                response.providerVerificationStatus()
        );
    }

    @Test
    void shouldReturnMissingSkillInformationForAnyRequirement() {

        ProviderService providerService =
                new ProviderService(
                        providerProfileId,
                        serviceItemId,
                        new BigDecimal("20000.00")
                );

        ProviderProfile profile = providerProfile();
        profile.verify();

        when(repository.findById(providerService.getId()))
                .thenReturn(Optional.of(providerService));

        when(profileRepository.findById(providerProfileId))
                .thenReturn(Optional.of(profile));

        when(verificationRepository
                .findFirstByProviderProfile_IdOrderBySubmittedAtDesc(
                        providerProfileId
                )).thenReturn(Optional.empty());

        mockCatalogLookup();

        when(eligibilityService.checkEligibility(
                providerProfileId,
                serviceItemId
        )).thenReturn(
                eligibleResponse(
                        "ANY",
                        List.of(skillA, skillB),
                        List.of(skillA),
                        List.of(skillB)
                )
        );

        ProviderServiceDetailsResponse response =
                service.getService(providerService.getId());

        assertEquals("ANY", response.qualificationRule());
        assertEquals(
                List.of(skillA),
                response.verifiedRequiredSkillIds()
        );
        assertEquals(
                List.of(skillB),
                response.missingSkillIds()
        );
    }

    @Test
    void shouldReturnMissingSkillInformationForAllRequirement() {

        ProviderService providerService =
                new ProviderService(
                        providerProfileId,
                        serviceItemId,
                        new BigDecimal("20000.00")
                );

        ProviderProfile profile = providerProfile();
        profile.verify();

        when(repository.findById(providerService.getId()))
                .thenReturn(Optional.of(providerService));

        when(profileRepository.findById(providerProfileId))
                .thenReturn(Optional.of(profile));

        when(verificationRepository
                .findFirstByProviderProfile_IdOrderBySubmittedAtDesc(
                        providerProfileId
                )).thenReturn(Optional.empty());

        mockCatalogLookup();

        when(eligibilityService.checkEligibility(
                providerProfileId,
                serviceItemId
        )).thenReturn(
                ineligibleResponse(
                        "Provider does not satisfy ALL requirements",
                        "ALL",
                        List.of(skillA, skillB),
                        List.of(skillA),
                        List.of(skillB)
                )
        );

        ProviderServiceDetailsResponse response =
                service.getService(providerService.getId());

        assertEquals("ALL", response.qualificationRule());
        assertEquals(
                List.of(skillA),
                response.verifiedRequiredSkillIds()
        );
        assertEquals(
                List.of(skillB),
                response.missingSkillIds()
        );
    }

    @Test
    void shouldReturnInactiveServiceDetailsInsteadOfNotFound() {

        ProviderService inactiveService =
                new ProviderService(
                        providerProfileId,
                        serviceItemId,
                        new BigDecimal("20000.00")
                );

        inactiveService.toggle();

        ProviderProfile profile = providerProfile();
        profile.verify();

        when(repository.findById(inactiveService.getId()))
                .thenReturn(Optional.of(inactiveService));

        when(profileRepository.findById(providerProfileId))
                .thenReturn(Optional.of(profile));

        when(verificationRepository
                .findFirstByProviderProfile_IdOrderBySubmittedAtDesc(
                        providerProfileId
                )).thenReturn(Optional.empty());

        mockCatalogLookup();

        when(eligibilityService.checkEligibility(
                providerProfileId,
                serviceItemId
        )).thenReturn(
                eligibleResponse(
                        "ANY",
                        List.of(skillA),
                        List.of(skillA),
                        List.of()
                )
        );

        ProviderServiceDetailsResponse response =
                service.getService(inactiveService.getId());

        assertNotNull(response);
        assertFalse(response.active());
    }

    @Test
    void shouldRejectDetailsLookupWhenServiceDoesNotExist() {

        UUID unknownServiceId = UUID.randomUUID();

        when(repository.findById(unknownServiceId))
                .thenReturn(Optional.empty());

        assertThrows(
                RuntimeException.class,
                () -> service.getService(unknownServiceId)
        );

        verifyNoInteractions(eligibilityService);
        verifyNoInteractions(catalogClient);
    }

    @Test
    void shouldNotCallEligibilityForAnotherProviderService() {

        ProviderService providerService =
                new ProviderService(
                        providerProfileId,
                        serviceItemId,
                        new BigDecimal("20000.00")
                );

        ProviderProfile profile = providerProfile();
        profile.verify();

        when(repository.findById(providerService.getId()))
                .thenReturn(Optional.of(providerService));

        when(profileRepository.findById(providerProfileId))
                .thenReturn(Optional.of(profile));

        when(verificationRepository
                .findFirstByProviderProfile_IdOrderBySubmittedAtDesc(
                        providerProfileId
                )).thenReturn(Optional.empty());

        mockCatalogLookup();

        when(eligibilityService.checkEligibility(
                providerProfileId,
                serviceItemId
        )).thenReturn(
                eligibleResponse(
                        "ANY",
                        List.of(skillA),
                        List.of(skillA),
                        List.of()
                )
        );

        service.getService(providerService.getId());

        verify(eligibilityService).checkEligibility(
                providerProfileId,
                serviceItemId
        );
    }
}
