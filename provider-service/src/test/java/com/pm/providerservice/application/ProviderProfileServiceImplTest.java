package com.pm.providerservice.application;

import com.pm.providerservice.api.dto.*;
import com.pm.providerservice.application.mapper.ProviderEventMapper;
import com.pm.providerservice.application.ports.OutboxDomainEventPublisher;
import com.pm.providerservice.application.service.impl.ProviderProfileServiceImpl;
import com.pm.providerservice.client.RatingClient;
import com.pm.providerservice.client.dto.ProviderRatingSummaryResponse;
import com.pm.providerservice.domain.ProviderProfile;
import com.pm.providerservice.domain.ProviderType;
import com.pm.providerservice.exception.ProviderProfileNotFoundException;
import com.pm.providerservice.repository.ProviderProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProviderProfileServiceImplTest {

    @Mock
    private ProviderProfileRepository repository;

    @Mock
    private RatingClient ratingClient;

    @Mock
    private OutboxDomainEventPublisher outboxEventPublisher;

    @Mock
    private ProviderEventMapper providerEventMapper;

    @InjectMocks
    private ProviderProfileServiceImpl service;

    private UUID providerId;
    private String authUserId;
    private Jwt jwt;

    @BeforeEach
    void setUp() {
        providerId = UUID.randomUUID();
        authUserId = UUID.randomUUID().toString();

        jwt = Jwt.withTokenValue("test-token")
                .subject(authUserId)
                .claim("email", "provider@example.com")
                .header("alg", "none")
                .build();
    }

    @Test
    void shouldCreateProviderProfileForAuthenticatedUser() {

        ProviderProfileCreateRequest request =
                new ProviderProfileCreateRequest(
                        "Emmanuel Plumbing",
                        "Plumbing"
                );

        ProviderProfile saved =
                new ProviderProfile(
                        authUserId,
                        "Emmanuel Plumbing",
                        "Plumbing",
                        "provider@example.com"
                );

        when(repository.findByAuthUserId(authUserId))
                .thenReturn(Optional.empty());

        when(repository.save(any(ProviderProfile.class)))
                .thenReturn(saved);

        OwnerProviderProfileResponse response =
                service.createMyProfile(jwt, request);

        assertNotNull(response);
        assertEquals("Emmanuel Plumbing", response.businessName());
        assertEquals("Plumbing", response.category());
        assertEquals("provider@example.com", response.email());

        verify(repository).save(any(ProviderProfile.class));
        verify(providerEventMapper).toCreatedEvent(saved);
        verify(outboxEventPublisher).publish(any());
    }

    @Test
    void shouldReturnExistingProfileInsteadOfCreatingDuplicate() {

        ProviderProfile existing =
                new ProviderProfile(
                        authUserId,
                        "Existing Business",
                        "Electrical",
                        "provider@example.com"
                );

        ProviderProfileCreateRequest request =
                new ProviderProfileCreateRequest(
                        "New Business",
                        "Plumbing"
                );

        when(repository.findByAuthUserId(authUserId))
                .thenReturn(Optional.of(existing));

        OwnerProviderProfileResponse response =
                service.createMyProfile(jwt, request);

        assertEquals("Existing Business", response.businessName());
        assertEquals("Electrical", response.category());

        verify(repository, never())
                .save(any(ProviderProfile.class));

        verify(providerEventMapper, never())
                .toCreatedEvent(any());

        verify(outboxEventPublisher, never())
                .publish(any());
    }

    @Test
    void shouldUpdateBusinessNameAndCategoryOnly() {

        ProviderProfile profile =
                new ProviderProfile(
                        authUserId,
                        "Old Business",
                        "Plumbing",
                        "provider@example.com"
                );

        profile.updateDescription("Existing description");
        profile.updatePhone("08011111111");

        ProviderProfileUpdateRequest request =
                new ProviderProfileUpdateRequest(
                        "Updated Business",
                        "Electrical"
                );

        when(repository.findByAuthUserId(authUserId))
                .thenReturn(Optional.of(profile));

        OwnerProviderProfileResponse response =
                service.updateMyProfile(jwt, request);

        assertEquals("Updated Business", profile.getBusinessName());
        assertEquals("Electrical", profile.getCategory());

        // Business identity update must preserve profile details.
        assertEquals("Existing description", profile.getDescription());
        assertEquals("08011111111", profile.getPhone());

        assertEquals("Updated Business", response.businessName());
        assertEquals("Electrical", response.category());

        verify(providerEventMapper).toUpdatedEvent(profile);
        verify(outboxEventPublisher).publish(any());
    }

    @Test
    void shouldUpdateDescriptionAndPhoneOnly() {

        ProviderProfile profile =
                new ProviderProfile(
                        authUserId,
                        "Existing Business",
                        "Plumbing",
                        "provider@example.com"
                );

        ProviderProfileDetailsUpdateRequest request =
                new ProviderProfileDetailsUpdateRequest(
                        "Professional plumbing installation and repairs",
                        null,
                        "08012345678"
                );

        when(repository.findByAuthUserId(authUserId))
                .thenReturn(Optional.of(profile));

        OwnerProviderProfileResponse response =
                service.updateProfileDetails(jwt, request);

        assertEquals(
                "Professional plumbing installation and repairs",
                profile.getDescription()
        );

        assertEquals("08012345678", profile.getPhone());

        // Profile details update must preserve business identity.
        assertEquals("Existing Business", profile.getBusinessName());
        assertEquals("Plumbing", profile.getCategory());

        assertEquals(
                "Professional plumbing installation and repairs",
                response.description()
        );

        assertEquals("08012345678", response.phone());

        verify(providerEventMapper).toUpdatedEvent(profile);
        verify(outboxEventPublisher).publish(any());
    }

    @Test
    void shouldPreserveUnspecifiedFieldsDuringProfileDetailsUpdate() {

        ProviderProfile profile =
                new ProviderProfile(
                        authUserId,
                        "Existing Business",
                        "Plumbing",
                        "provider@example.com"
                );

        profile.updateDescription("Existing description");
        profile.updatePhone("08011111111");
        profile.updateYearsOfExperience(5);

        // Only description is being changed.
        ProviderProfileDetailsUpdateRequest request =
                new ProviderProfileDetailsUpdateRequest(
                        "Updated description",
                        null,
                        null
                );

        when(repository.findByAuthUserId(authUserId))
                .thenReturn(Optional.of(profile));

        OwnerProviderProfileResponse response =
                service.updateProfileDetails(jwt, request);

        assertEquals("Updated description", profile.getDescription());
        assertEquals("08011111111", profile.getPhone());
        assertEquals(5, profile.getYearsOfExperience());

        assertEquals(5, response.yearsOfExperience());

        verify(providerEventMapper).toUpdatedEvent(profile);
        verify(outboxEventPublisher).publish(any());
    }

    @Test
    void shouldUpdateYearsOfExperience() {

        ProviderProfile profile =
                new ProviderProfile(
                        authUserId,
                        "Existing Business",
                        "Plumbing",
                        "provider@example.com"
                );

        profile.updateDescription("Existing description");
        profile.updatePhone("08011111111");
        profile.updateYearsOfExperience(5);

        ProviderProfileDetailsUpdateRequest request =
                new ProviderProfileDetailsUpdateRequest(
                        null,
                        12,
                        null
                );

        when(repository.findByAuthUserId(authUserId))
                .thenReturn(Optional.of(profile));

        OwnerProviderProfileResponse response =
                service.updateProfileDetails(jwt, request);

        assertEquals(12, profile.getYearsOfExperience());
        assertEquals(12, response.yearsOfExperience());

        // Updating experience must not overwrite other profile details.
        assertEquals("Existing description", profile.getDescription());
        assertEquals("08011111111", profile.getPhone());

        verify(providerEventMapper).toUpdatedEvent(profile);
        verify(outboxEventPublisher).publish(any());
    }

    @Test
    void shouldUpdateProfilePhotoMediaReference() {

        UUID mediaId = UUID.randomUUID();

        ProviderProfile profile =
                new ProviderProfile(
                        authUserId,
                        "Business",
                        "Plumbing",
                        "provider@example.com"
                );

        when(repository.findByAuthUserId(authUserId))
                .thenReturn(Optional.of(profile));

        OwnerProviderProfileResponse response =
                service.updateProfilePhoto(jwt, mediaId);

        assertEquals(mediaId, profile.getProfilePhotoMediaId());
        assertEquals(mediaId, response.profilePhotoMediaId());

        verify(providerEventMapper).toUpdatedEvent(profile);
        verify(outboxEventPublisher).publish(any());
    }

    @Test
    void shouldRejectProfileOperationWhenProfileDoesNotExist() {

        when(repository.findByAuthUserId(authUserId))
                .thenReturn(Optional.empty());

        assertThrows(
                ProviderProfileNotFoundException.class,
                () -> service.getMyProfile(jwt)
        );

        verify(repository).findByAuthUserId(authUserId);
    }

    @Test
    void shouldUseRatingServiceSummaryWhenAvailable() {

        ProviderProfile profile =
                new ProviderProfile(
                        authUserId,
                        "Business",
                        "Plumbing",
                        "provider@example.com"
                );

        ReflectionTestUtils.setField(
                profile,
                "id",
                providerId
        );

        ProviderRatingSummaryResponse summary =
                new ProviderRatingSummaryResponse(
                        providerId,
                        4.7,
                        25
                );

        when(repository.findByAuthUserId(authUserId))
                .thenReturn(Optional.of(profile));

        when(ratingClient.getProviderRatingSummary(providerId))
                .thenReturn(summary);

        OwnerProviderProfileResponse response =
                service.getMyProfile(jwt);

        assertEquals(4.7, response.averageRating());
        assertEquals(25, response.ratingCount());

        verify(ratingClient)
                .getProviderRatingSummary(providerId);
    }

    @Test
    void shouldFallBackToStoredRatingSnapshotWhenRatingServiceFails() {

        ProviderProfile profile =
                new ProviderProfile(
                        authUserId,
                        "Business",
                        "Plumbing",
                        "provider@example.com"
                );

        when(repository.findByAuthUserId(authUserId))
                .thenReturn(Optional.of(profile));

        when(ratingClient.getProviderRatingSummary(any(UUID.class)))
                .thenThrow(
                        new RuntimeException(
                                "Rating service unavailable"
                        )
                );

        OwnerProviderProfileResponse response =
                service.getMyProfile(jwt);

        assertEquals(0.0, response.averageRating());
        assertEquals(0, response.ratingCount());
    }

    @Test
    void shouldRegisterIndividualProvider() {

        ProviderProfileCreateRequest request =
                new ProviderProfileCreateRequest(
                        ProviderType.INDIVIDUAL,
                        "Emmanuel",
                        "Nde",
                        "Emmanuel Electrical Works",
                        null,
                        "Electrical"
                );

        when(repository.findByAuthUserId(authUserId))
                .thenReturn(Optional.empty());

        when(repository.save(any(ProviderProfile.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        OwnerProviderProfileResponse response =
                service.createMyProfile(jwt, request);

        assertNotNull(response);
        assertEquals(ProviderType.INDIVIDUAL, response.providerType());
        assertEquals("Emmanuel", response.firstName());
        assertEquals("Nde", response.lastName());
        assertEquals(
                "Emmanuel Electrical Works",
                response.displayName()
        );
        assertNull(response.businessName());

        verify(repository).save(any(ProviderProfile.class));
        verify(providerEventMapper).toCreatedEvent(any(ProviderProfile.class));
    }

    @Test
    void shouldRegisterBusinessProvider() {

        ProviderProfileCreateRequest request =
                new ProviderProfileCreateRequest(
                        ProviderType.BUSINESS,
                        null,
                        null,
                        "RANO PIPES AND SERVICES",
                        "RANO PIPES AND SERVICES",
                        "Plumbing"
                );

        when(repository.findByAuthUserId(authUserId))
                .thenReturn(Optional.empty());

        when(repository.save(any(ProviderProfile.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        OwnerProviderProfileResponse response =
                service.createMyProfile(jwt, request);

        assertNotNull(response);
        assertEquals(ProviderType.BUSINESS, response.providerType());
        assertEquals(
                "RANO PIPES AND SERVICES",
                response.businessName()
        );
        assertEquals(
                "RANO PIPES AND SERVICES",
                response.displayName()
        );

        verify(repository).save(any(ProviderProfile.class));
        verify(providerEventMapper).toCreatedEvent(any(ProviderProfile.class));
    }

    @Test
    void shouldRejectIndividualRegistrationWithoutFirstName() {

        ProviderProfileCreateRequest request =
                new ProviderProfileCreateRequest(
                        ProviderType.INDIVIDUAL,
                        null,
                        "Nde",
                        "Emmanuel Electrical Works",
                        "Emmanuel Electrical Works",
                        "Electrical"
                );

        assertThrows(
                ResponseStatusException.class,
                () -> service.createMyProfile(jwt, request)
        );

        verify(repository, never()).findByAuthUserId(anyString());
        verify(repository, never()).save(any(ProviderProfile.class));
        verifyNoInteractions(outboxEventPublisher);
    }

    @Test
    void shouldRejectBusinessRegistrationWithoutBusinessName() {

        ProviderProfileCreateRequest request =
                new ProviderProfileCreateRequest(
                        ProviderType.BUSINESS,
                        null,
                        null,
                        "RANO Pipes and Services",
                        null,
                        "Plumbing"
                );

        assertThrows(
                ResponseStatusException.class,
                () -> service.createMyProfile(jwt, request)
        );

        verify(repository, never()).findByAuthUserId(anyString());
        verify(repository, never()).save(any(ProviderProfile.class));
        verifyNoInteractions(outboxEventPublisher);
    }

    @Test
    void shouldUpdateIndividualProviderIdentity() {

        ProviderProfile profile =
                new ProviderProfile(
                        authUserId,
                        ProviderType.INDIVIDUAL,
                        "Emmanuel",
                        "Nde",
                        "Emmanuel Electrical Works",
                        null,
                        "Electrical",
                        "provider@example.com"
                );

        ProviderIdentityUpdateRequest request =
                new ProviderIdentityUpdateRequest(
                        "Emmanuel Professional Electrical Services",
                        "Emmanuel",
                        "Nde",
                        null
                );

        when(repository.findByAuthUserId(authUserId))
                .thenReturn(Optional.of(profile));

        OwnerProviderProfileResponse response =
                service.updateIdentity(jwt, request);

        assertEquals(ProviderType.INDIVIDUAL, profile.getProviderType());
        assertEquals(
                "Emmanuel Professional Electrical Services",
                profile.getDisplayName()
        );
        assertEquals("Emmanuel", profile.getFirstName());
        assertEquals("Nde", profile.getLastName());
        assertNull(profile.getBusinessName());

        assertEquals(
                "Emmanuel Professional Electrical Services",
                response.displayName()
        );

        verify(providerEventMapper).toUpdatedEvent(profile);
    }

    @Test
    void shouldUpdateBusinessProviderIdentity() {

        ProviderProfile profile =
                new ProviderProfile(
                        authUserId,
                        "Old Business Name",
                        "Plumbing",
                        "provider@example.com"
                );

        ProviderIdentityUpdateRequest request =
                new ProviderIdentityUpdateRequest(
                        "RANO PIPES AND SERVICES",
                        null,
                        null,
                        "RANO PIPES AND SERVICES"
                );

        when(repository.findByAuthUserId(authUserId))
                .thenReturn(Optional.of(profile));

        OwnerProviderProfileResponse response =
                service.updateIdentity(jwt, request);

        assertEquals(ProviderType.BUSINESS, profile.getProviderType());
        assertEquals(
                "RANO PIPES AND SERVICES",
                profile.getBusinessName()
        );
        assertEquals(
                "RANO PIPES AND SERVICES",
                profile.getDisplayName()
        );

        assertEquals(
                "RANO PIPES AND SERVICES",
                response.businessName()
        );

        verify(providerEventMapper).toUpdatedEvent(profile);
    }

    @Test
    void shouldRegisterIndividualProviderWithBusinessName() {

        ProviderProfileCreateRequest request =
                new ProviderProfileCreateRequest(
                        ProviderType.INDIVIDUAL,
                        "Emmanuel",
                        "Nde",
                        "Emmanuel Electrical Works",
                        "Emmanuel Electrical Works",
                        "Electrical"
                );

        when(repository.findByAuthUserId(authUserId))
                .thenReturn(Optional.empty());

        when(repository.save(any(ProviderProfile.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        OwnerProviderProfileResponse response =
                service.createMyProfile(jwt, request);

        assertEquals(ProviderType.INDIVIDUAL, response.providerType());
        assertEquals("Emmanuel", response.firstName());
        assertEquals("Nde", response.lastName());
        assertEquals(
                "Emmanuel Electrical Works",
                response.displayName()
        );
        assertEquals(
                "Emmanuel Electrical Works",
                response.businessName()
        );

        verify(repository).save(any(ProviderProfile.class));
        verify(providerEventMapper).toCreatedEvent(any(ProviderProfile.class));
    }

    @Test
    void shouldUpdateIndividualProviderBusinessName() {

        ProviderProfile profile =
                new ProviderProfile(
                        authUserId,
                        ProviderType.INDIVIDUAL,
                        "Emmanuel",
                        "Nde",
                        "Emmanuel Electrical Works",
                        null,
                        "Electrical",
                        "provider@example.com"
                );

        ProviderIdentityUpdateRequest request =
                new ProviderIdentityUpdateRequest(
                        "Emmanuel Electrical Works",
                        "Emmanuel",
                        "Nde",
                        "Emmanuel Electrical Works"
                );

        when(repository.findByAuthUserId(authUserId))
                .thenReturn(Optional.of(profile));

        OwnerProviderProfileResponse response =
                service.updateIdentity(jwt, request);

        assertEquals(ProviderType.INDIVIDUAL, response.providerType());
        assertEquals(
                "Emmanuel Electrical Works",
                response.businessName()
        );

        verify(providerEventMapper).toUpdatedEvent(profile);
        verify(outboxEventPublisher).publish(any());
    }
}