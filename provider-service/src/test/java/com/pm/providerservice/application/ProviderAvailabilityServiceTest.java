package com.pm.providerservice.application;

import com.pm.providerservice.api.dto.request.UpdateProviderAvailabilityRequest;
import com.pm.providerservice.api.dto.response.ProviderAvailabilityResponse;
import com.pm.providerservice.application.mapper.ProviderEventMapper;
import com.pm.providerservice.application.ports.OutboxDomainEventPublisher;
import com.pm.providerservice.application.service.impl.ProviderProfileServiceImpl;
import com.pm.providerservice.client.MediaPortfolioClient;
import com.pm.providerservice.client.RatingClient;
import com.pm.providerservice.domain.ProviderProfile;
import com.pm.providerservice.exception.ProviderProfileNotFoundException;
import com.pm.providerservice.repository.ProviderProfileRepository;
import com.pm.providerservice.repository.ProviderSkillAssessmentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProviderAvailabilityServiceTest {

    @Mock
    private ProviderProfileRepository repository;

    @Mock
    private RatingClient ratingClient;

    @Mock
    private MediaPortfolioClient mediaPortfolioClient;

    @Mock
    private OutboxDomainEventPublisher outboxEventPublisher;

    @Mock
    private ProviderEventMapper providerEventMapper;

    @Mock
    private ProviderSkillAssessmentRepository assessmentRepository;

    private ProviderProfileServiceImpl service;

    private String authUserId;
    private Jwt jwt;
    private ProviderProfile profile;

    @BeforeEach
    void setUp() {

        service = new ProviderProfileServiceImpl(
                repository,
                ratingClient,
                mediaPortfolioClient,
                outboxEventPublisher,
                providerEventMapper,
                assessmentRepository
        );

        authUserId = UUID.randomUUID().toString();

        jwt = Jwt.withTokenValue("test-token")
                .subject(authUserId)
                .header("alg", "none")
                .build();

        profile = new ProviderProfile(
                authUserId,
                "Test Plumbing",
                "Plumbing",
                "provider@example.com"
        );
    }

    @Test
    void newProviderShouldAcceptBookingsByDefault() {

        assertTrue(profile.isAcceptingBookings());
        assertNull(profile.getAvailabilityUpdatedAt());
    }

    @Test
    void shouldReturnCurrentAvailability() {

        when(repository.findByAuthUserId(authUserId))
                .thenReturn(Optional.of(profile));

        ProviderAvailabilityResponse response =
                service.getMyAvailability(jwt);

        assertTrue(response.acceptingBookings());
        assertNull(response.updatedAt());
    }

    @Test
    void shouldDisableBookingAvailability() {

        when(repository.findByAuthUserId(authUserId))
                .thenReturn(Optional.of(profile));

        ProviderAvailabilityResponse response =
                service.updateMyAvailability(
                        jwt,
                        new UpdateProviderAvailabilityRequest(false)
                );

        assertFalse(response.acceptingBookings());
        assertNotNull(response.updatedAt());
        assertFalse(profile.isAcceptingBookings());

        verify(repository).findByAuthUserId(authUserId);
    }

    @Test
    void shouldEnableBookingAvailabilityAgain() {

        profile.updateAvailability(false);

        when(repository.findByAuthUserId(authUserId))
                .thenReturn(Optional.of(profile));

        ProviderAvailabilityResponse response =
                service.updateMyAvailability(
                        jwt,
                        new UpdateProviderAvailabilityRequest(true)
                );

        assertTrue(response.acceptingBookings());
        assertNotNull(response.updatedAt());
        assertTrue(profile.isAcceptingBookings());
    }

    @Test
    void shouldNotUpdateAvailabilityWhenProfileDoesNotExist() {

        when(repository.findByAuthUserId(authUserId))
                .thenReturn(Optional.empty());

        assertThrows(
                ProviderProfileNotFoundException.class,
                () -> service.updateMyAvailability(
                        jwt,
                        new UpdateProviderAvailabilityRequest(false)
                )
        );
    }
}
