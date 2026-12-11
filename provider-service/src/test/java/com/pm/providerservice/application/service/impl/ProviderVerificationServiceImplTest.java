package com.pm.providerservice.application.service.impl;

import com.pm.contracts.provider.ProviderIdentityVerificationStatus;
import com.pm.contracts.provider.ProviderIdentityVerificationUpdatedEvent;
import com.pm.providerservice.api.dto.request.ReviewProviderVerificationRequest;
import com.pm.providerservice.api.dto.response.ProviderVerificationResponse;
import com.pm.providerservice.application.ports.OutboxDomainEventPublisher;
import com.pm.providerservice.client.MediaValidationClient;
import com.pm.providerservice.domain.ProviderProfile;
import com.pm.providerservice.domain.ProviderVerification;
import com.pm.providerservice.domain.ProviderVerificationStatus;
import com.pm.providerservice.repository.ProviderProfileRepository;
import com.pm.providerservice.repository.ProviderVerificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProviderVerificationServiceImplTest {

    @Mock
    private ProviderProfileRepository profileRepository;

    @Mock
    private ProviderVerificationRepository verificationRepository;

    @Mock
    private MediaValidationClient mediaValidationClient;

    @Mock
    private OutboxDomainEventPublisher outboxEventPublisher;

    private ProviderVerificationServiceImpl service;

    private ProviderProfile profile;
    private ProviderVerification verification;
    private Jwt adminJwt;

    private UUID profileId;
    private UUID verificationId;

    @BeforeEach
    void setUp() {
        service = new ProviderVerificationServiceImpl(
                profileRepository,
                verificationRepository,
                mediaValidationClient,
                outboxEventPublisher
        );

        profileId = UUID.randomUUID();
        verificationId = UUID.randomUUID();

        profile = new ProviderProfile(
                UUID.randomUUID().toString(),
                "Emmanuel Services",
                "Plumbing",
                "provider@example.com"
        );

        ReflectionTestUtils.setField(profile, "id", profileId);

        // The provider was previously verified.
        profile.verify();

        verification = ProviderVerification.submit(
                profile,
                "identity-document",
                "proof-of-address"
        );

        verification.approve(
                "original-admin",
                "Documents checked"
        );

        ReflectionTestUtils.setField(
                verification,
                "id",
                verificationId
        );

        ReflectionTestUtils.setField(
                verification,
                "version",
                1L
        );

        adminJwt = Jwt.withTokenValue("admin-token")
                .subject("admin-user-123")
                .header("alg", "none")
                .build();
    }

    /**
     * Stubs only verification retrieval.
     */
    private void stubVerificationLookup() {
        when(verificationRepository.findById(verificationId))
                .thenReturn(Optional.of(verification));
    }

    /**
     * Stubs persistence only for tests that successfully
     * transition and save a verification.
     */
    private void stubVerificationSave() {
        when(verificationRepository.saveAndFlush(
                any(ProviderVerification.class)
        )).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void shouldSuspendVerifiedProviderAndPublishSuspendedEvent() {
        stubVerificationLookup();
        stubVerificationSave();

        ProviderVerificationResponse response = service.suspend(
                adminJwt,
                verificationId,
                new ReviewProviderVerificationRequest(
                        "Verification suspended pending investigation."
                )
        );

        assertEquals(
                ProviderVerificationStatus.SUSPENDED,
                response.status()
        );

        assertEquals(
                ProviderVerificationStatus.SUSPENDED,
                verification.getStatus()
        );

        assertEquals(
                "admin-user-123",
                verification.getReviewedBy()
        );

        assertEquals(
                "Verification suspended pending investigation.",
                verification.getReviewNote()
        );

        // Suspension preserves the historical profile verification flag.
        assertTrue(profile.isVerified());

        // Suspension must not deactivate the provider account.
        assertTrue(profile.isAccountActive());

        verify(verificationRepository).saveAndFlush(verification);

        ArgumentCaptor<ProviderIdentityVerificationUpdatedEvent> eventCaptor =
                ArgumentCaptor.forClass(
                        ProviderIdentityVerificationUpdatedEvent.class
                );

        verify(outboxEventPublisher).publish(eventCaptor.capture());

        ProviderIdentityVerificationUpdatedEvent event =
                eventCaptor.getValue();

        assertEquals(profileId, event.providerId());
        assertEquals(verificationId, event.verificationId());

        assertEquals(
                ProviderIdentityVerificationStatus.SUSPENDED,
                event.verificationStatus()
        );

        assertEquals(1L, event.stateVersion());
    }

    @Test
    void shouldReinstateSuspendedProviderAndPublishVerifiedEvent() {
        // Establish the suspended state before invoking the service.
        verification.suspend(
                "original-admin",
                "Temporary suspension"
        );

        ReflectionTestUtils.setField(
                verification,
                "version",
                2L
        );

        stubVerificationLookup();
        stubVerificationSave();

        ProviderVerificationResponse response = service.reinstate(
                adminJwt,
                verificationId,
                new ReviewProviderVerificationRequest(
                        "Investigation completed; verification reinstated."
                )
        );

        assertEquals(
                ProviderVerificationStatus.VERIFIED,
                response.status()
        );

        assertEquals(
                ProviderVerificationStatus.VERIFIED,
                verification.getStatus()
        );

        assertTrue(profile.isVerified());
        assertTrue(profile.isAccountActive());

        assertEquals(
                "admin-user-123",
                verification.getReviewedBy()
        );

        assertEquals(
                "Investigation completed; verification reinstated.",
                verification.getReviewNote()
        );

        verify(verificationRepository).saveAndFlush(verification);

        ArgumentCaptor<ProviderIdentityVerificationUpdatedEvent> eventCaptor =
                ArgumentCaptor.forClass(
                        ProviderIdentityVerificationUpdatedEvent.class
                );

        verify(outboxEventPublisher).publish(eventCaptor.capture());

        ProviderIdentityVerificationUpdatedEvent event =
                eventCaptor.getValue();

        assertEquals(
                ProviderIdentityVerificationStatus.VERIFIED,
                event.verificationStatus()
        );

        assertEquals(2L, event.stateVersion());
    }

    @Test
    void shouldNotReinstateVerificationThatIsNotSuspended() {
        stubVerificationLookup();

        assertEquals(
                ProviderVerificationStatus.VERIFIED,
                verification.getStatus()
        );

        assertThrows(
                IllegalStateException.class,
                () -> service.reinstate(
                        adminJwt,
                        verificationId,
                        new ReviewProviderVerificationRequest(
                                "Reinstate verification"
                        )
                )
        );

        verify(verificationRepository, never())
                .saveAndFlush(any(ProviderVerification.class));

        verifyNoInteractions(outboxEventPublisher);
    }

    @Test
    void shouldRejectSuspensionWhenReviewerIsMissing() {
        assertThrows(
                ResponseStatusException.class,
                () -> service.suspend(
                        null,
                        verificationId,
                        new ReviewProviderVerificationRequest(
                                "Suspend verification"
                        )
                )
        );

        verifyNoInteractions(verificationRepository);
        verifyNoInteractions(outboxEventPublisher);
    }

    @Test
    void shouldRejectSuspensionWhenReviewNoteIsBlank() {
        stubVerificationLookup();

        assertThrows(
                ResponseStatusException.class,
                () -> service.suspend(
                        adminJwt,
                        verificationId,
                        new ReviewProviderVerificationRequest("   ")
                )
        );

        assertEquals(
                ProviderVerificationStatus.VERIFIED,
                verification.getStatus()
        );

        verify(verificationRepository, never())
                .saveAndFlush(any(ProviderVerification.class));

        verifyNoInteractions(outboxEventPublisher);
    }
}
