package com.pm.searchservice.infrastructure.consumer.provider;

import com.pm.contracts.provider.ProviderCreatedEvent;
import com.pm.contracts.provider.ProviderDeletedEvent;
import com.pm.contracts.provider.ProviderUpdatedEvent;
import com.pm.contracts.provider.ProviderUpdatedEventV2;
import com.pm.searchservice.domain.model.ProviderSearchDocument;
import com.pm.searchservice.domain.ports.out.ProviderSearchRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProviderEventHandlerTest {

    @Mock
    private ProviderSearchRepository providerRepository;

    private ProviderEventHandler handler;

    private UUID providerId;
    private UUID mediaId;

    @BeforeEach
    void setUp() {
        handler = new ProviderEventHandler(providerRepository);
        providerId = UUID.randomUUID();
        mediaId = UUID.randomUUID();
    }

    @Test
    void shouldCreateProviderProjectionWithoutExperience() {

        ProviderCreatedEvent event = new ProviderCreatedEvent(
                UUID.randomUUID(),
                1,
                Instant.now(),
                providerId,
                "auth-user-123",
                "Newton Electrical",
                "newton@example.com",
                "ELECTRICAL",
                "Electrical installation and repairs",
                "08012345678",
                true,
                mediaId
        );

        handler.handle(event);

        ProviderSearchDocument saved = captureSavedDocument();

        assertEquals(providerId, saved.getProviderId());
        assertEquals("Newton Electrical", saved.getProviderName());
        assertEquals(
                "Electrical installation and repairs",
                saved.getDescription()
        );
        assertTrue(saved.isVerified());
        assertEquals(mediaId, saved.getProfilePhotoMediaId());
        assertNull(saved.getYearsOfExperience());
        assertTrue(saved.getServices().isEmpty());
    }

    @Test
    void shouldPreserveExistingExperienceWhenHandlingV1Update() {

        ProviderSearchDocument.ServiceSearchItem service =
                new ProviderSearchDocument.ServiceSearchItem(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        "Electrical installation",
                        UUID.randomUUID(),
                        "Electrical Services",
                        new BigDecimal("25000.00"),
                        true
                );

        ProviderSearchDocument existing =
                new ProviderSearchDocument(
                        providerId,
                        "Old Business Name",
                        "Old description",
                        12,
                        "Abuja",
                        new BigDecimal("4.50"),
                        12,
                        false,
                        UUID.randomUUID(),
                        List.of(service)
                );

        when(providerRepository.findByProviderId(providerId))
                .thenReturn(Optional.of(existing));

        ProviderUpdatedEvent event = new ProviderUpdatedEvent(
                UUID.randomUUID(),
                1,
                Instant.now(),
                providerId,
                "auth-user-123",
                "Newton Electrical",
                "newton@example.com",
                "ELECTRICAL",
                "Updated electrical services",
                "08012345678",
                true,
                mediaId
        );

        handler.handle(event);

        ProviderSearchDocument saved = captureSavedDocument();

        assertEquals("Newton Electrical", saved.getProviderName());
        assertEquals(
                "Updated electrical services",
                saved.getDescription()
        );
        assertEquals(12, saved.getYearsOfExperience());
        assertEquals("Abuja", saved.getLocation());
        assertEquals(new BigDecimal("4.50"), saved.getRating());
        assertEquals(12, saved.getReviewCount());
        assertTrue(saved.isVerified());
        assertEquals(mediaId, saved.getProfilePhotoMediaId());
        assertEquals(List.of(service), saved.getServices());
    }

    @Test
    void shouldUpdateExperienceWhenHandlingV2Update() {

        ProviderSearchDocument.ServiceSearchItem service =
                new ProviderSearchDocument.ServiceSearchItem(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        "Electrical installation",
                        UUID.randomUUID(),
                        "Electrical Services",
                        new BigDecimal("25000.00"),
                        true
                );

        ProviderSearchDocument existing =
                new ProviderSearchDocument(
                        providerId,
                        "Old Business Name",
                        "Old description",
                        5,
                        "Abuja",
                        new BigDecimal("4.50"),
                        12,
                        false,
                        UUID.randomUUID(),
                        List.of(service)
                );

        when(providerRepository.findByProviderId(providerId))
                .thenReturn(Optional.of(existing));

        handler.handle(updatedV2Event(18));

        ProviderSearchDocument saved = captureSavedDocument();

        assertEquals(18, saved.getYearsOfExperience());
        assertEquals("Newton Electrical", saved.getProviderName());
        assertEquals(
                "Updated electrical services",
                saved.getDescription()
        );
        assertEquals("Abuja", saved.getLocation());
        assertEquals(new BigDecimal("4.50"), saved.getRating());
        assertEquals(12, saved.getReviewCount());
        assertTrue(saved.isVerified());
        assertEquals(mediaId, saved.getProfilePhotoMediaId());
        assertEquals(List.of(service), saved.getServices());
    }

    @Test
    void shouldCreateProjectionWhenV2UpdateArrivesBeforeCreatedEvent() {

        when(providerRepository.findByProviderId(providerId))
                .thenReturn(Optional.empty());

        handler.handle(updatedV2Event(12));

        ProviderSearchDocument saved = captureSavedDocument();

        assertEquals(providerId, saved.getProviderId());
        assertEquals(12, saved.getYearsOfExperience());
        assertNull(saved.getLocation());
        assertNull(saved.getRating());
        assertEquals(0, saved.getReviewCount());
        assertTrue(saved.getServices().isEmpty());
    }

    @Test
    void shouldAllowNullExperienceInV2Update() {

        when(providerRepository.findByProviderId(providerId))
                .thenReturn(Optional.empty());

        handler.handle(updatedV2Event(null));

        ProviderSearchDocument saved = captureSavedDocument();

        assertNull(saved.getYearsOfExperience());
    }

    @Test
    void shouldDeleteProviderProjection() {

        ProviderDeletedEvent event = new ProviderDeletedEvent(
                UUID.randomUUID(),
                1,
                Instant.now(),
                providerId
        );

        handler.handle(event);

        verify(providerRepository).deleteByProviderId(providerId);
        verify(providerRepository, never()).save(any());
    }

    private ProviderUpdatedEventV2 updatedV2Event(
            Integer experience
    ) {
        return new ProviderUpdatedEventV2(
                UUID.randomUUID(),
                2,
                Instant.now(),
                providerId,
                "auth-user-123",
                "Newton Electrical",
                "newton@example.com",
                "ELECTRICAL",
                "Updated electrical services",
                "08012345678",
                true,
                mediaId,
                experience
        );
    }

    private ProviderSearchDocument captureSavedDocument() {

        ArgumentCaptor<ProviderSearchDocument> captor =
                ArgumentCaptor.forClass(ProviderSearchDocument.class);

        verify(providerRepository).save(captor.capture());

        return captor.getValue();
    }
}
