package com.pm.providerservice.application.service.impl;

import com.pm.providerservice.api.dto.response.ProviderServiceEligibilityResponse;
import com.pm.providerservice.client.CatalogClient;
import com.pm.providerservice.client.dto.ApiResponse;
import com.pm.providerservice.client.dto.CatalogServiceItemResponse;
import com.pm.providerservice.client.dto.CatalogSkillItemResponse;
import com.pm.providerservice.domain.ProviderProfile;
import com.pm.providerservice.domain.ProviderSkill;
import com.pm.providerservice.domain.ProviderSkillStatus;
import com.pm.providerservice.domain.ProviderVerification;
import com.pm.providerservice.domain.ProviderVerificationStatus;
import com.pm.providerservice.repository.ProviderProfileRepository;
import com.pm.providerservice.repository.ProviderSkillRepository;
import com.pm.providerservice.repository.ProviderVerificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProviderServiceEligibilityServiceImplTest {

    @Mock
    private ProviderProfileRepository profileRepository;

    @Mock
    private ProviderSkillRepository skillRepository;

    @Mock
    private ProviderVerificationRepository verificationRepository;

    @Mock
    private CatalogClient catalogClient;

    private ProviderServiceEligibilityServiceImpl service;

    private ProviderProfile profile;
    private UUID profileId;
    private UUID serviceItemId;
    private UUID categoryId;
    private UUID skillId;

    @BeforeEach
    void setUp() {
        service = new ProviderServiceEligibilityServiceImpl(
                profileRepository,
                skillRepository,
                verificationRepository,
                catalogClient
        );

        profileId = UUID.randomUUID();
        serviceItemId = UUID.randomUUID();
        categoryId = UUID.randomUUID();
        skillId = UUID.randomUUID();

        profile = new ProviderProfile(
                UUID.randomUUID().toString(),
                "Emmanuel Services",
                "Plumbing",
                "provider@example.com"
        );

        ReflectionTestUtils.setField(profile, "id", profileId);

        // Historical profile flag remains true during suspension.
        profile.verify();

        when(profileRepository.findById(profileId))
                .thenReturn(Optional.of(profile));

        when(catalogClient.getServiceById(serviceItemId))
                .thenReturn(new ApiResponse<>(
                        true,
                        activeCatalogService(),
                        null
                ));

        ProviderSkill verifiedSkill = ProviderSkill.registered(
                profile,
                categoryId,
                skillId,
                "Verified plumbing experience"
        );

        verifiedSkill.updateVerificationStatus(ProviderSkillStatus.VERIFIED);

        when(skillRepository.findAllByProviderProfile_IdAndStatus(
                profileId,
                ProviderSkillStatus.VERIFIED
        )).thenReturn(List.of(verifiedSkill));
    }

    @Test
    void shouldRejectEligibilityWhenLatestVerificationIsSuspended() {
        ProviderVerification suspendedVerification =
                verificationWithStatus(ProviderVerificationStatus.SUSPENDED);

        when(verificationRepository
                .findFirstByProviderProfile_IdOrderBySubmittedAtDesc(profileId))
                .thenReturn(Optional.of(suspendedVerification));

        ProviderServiceEligibilityResponse response =
                service.checkEligibility(profileId, serviceItemId);

        assertFalse(response.eligible());
        assertFalse(response.providerIdentityVerified());
        assertTrue(response.reason().toLowerCase().contains("suspend"));

        // The profile's historical flag is deliberately not cleared.
        assertTrue(profile.isVerified());

        verify(skillRepository).findAllByProviderProfile_IdAndStatus(
                profileId,
                ProviderSkillStatus.VERIFIED
        );
    }

    @Test
    void shouldAllowEligibilityWhenLatestVerificationIsVerified() {
        ProviderVerification verifiedVerification =
                verificationWithStatus(ProviderVerificationStatus.VERIFIED);

        when(verificationRepository
                .findFirstByProviderProfile_IdOrderBySubmittedAtDesc(profileId))
                .thenReturn(Optional.of(verifiedVerification));

        ProviderServiceEligibilityResponse response =
                service.checkEligibility(profileId, serviceItemId);

        assertTrue(response.eligible());
        assertTrue(response.providerIdentityVerified());
        assertEquals(
                "Provider is eligible for this service",
                response.reason()
        );
    }

    @Test
    void shouldRejectEligibilityWhenLatestVerificationIsPendingReview() {
        ProviderVerification pendingVerification =
                verificationWithStatus(ProviderVerificationStatus.PENDING_REVIEW);

        when(verificationRepository
                .findFirstByProviderProfile_IdOrderBySubmittedAtDesc(profileId))
                .thenReturn(Optional.of(pendingVerification));

        ProviderServiceEligibilityResponse response =
                service.checkEligibility(profileId, serviceItemId);

        assertFalse(response.eligible());
        assertFalse(response.providerIdentityVerified());
    }

    @Test
    void shouldRejectEligibilityWhenAccountIsInactiveEvenIfVerificationIsVerified() {
        profile.deactivateAccount();

        ProviderVerification verifiedVerification =
                verificationWithStatus(ProviderVerificationStatus.VERIFIED);

        when(verificationRepository
                .findFirstByProviderProfile_IdOrderBySubmittedAtDesc(profileId))
                .thenReturn(Optional.of(verifiedVerification));

        ProviderServiceEligibilityResponse response =
                service.checkEligibility(profileId, serviceItemId);

        assertFalse(response.eligible());
        assertEquals(
                "Provider account is deactivated",
                response.reason()
        );
    }

    @Test
    void shouldRejectEligibilityWhenProviderIsNotAcceptingBookings() {
        profile.updateAvailability(false);

        ProviderVerification verifiedVerification =
                verificationWithStatus(ProviderVerificationStatus.VERIFIED);

        when(verificationRepository
                .findFirstByProviderProfile_IdOrderBySubmittedAtDesc(profileId))
                .thenReturn(Optional.of(verifiedVerification));

        ProviderServiceEligibilityResponse response =
                service.checkEligibility(profileId, serviceItemId);

        assertFalse(response.eligible());
        assertEquals(
                "Provider is not accepting bookings",
                response.reason()
        );
    }

    private ProviderVerification verificationWithStatus(
            ProviderVerificationStatus status
    ) {
        ProviderVerification verification = ProviderVerification.submit(
                profile,
                "identity-document",
                "proof-of-address"
        );

        ReflectionTestUtils.setField(
                verification,
                "status",
                status
        );

        return verification;
    }

    private CatalogServiceItemResponse activeCatalogService() {
        return new CatalogServiceItemResponse(
                serviceItemId,
                "Pipe Repair",
                "Professional pipe repair",
                categoryId,
                "Plumbing",
                true,
                "ANY",
                List.of(new CatalogSkillItemResponse(
                        skillId,
                        categoryId,
                        "Pipe Repair",
                        "Pipe repair skill",
                        true
                ))
        );
    }
}
