package com.pm.searchservice.infrastructure.consumer.rating;

import com.pm.contracts.rating.CustomerRatedEvent;
import com.pm.contracts.rating.CustomerRatingDeletedEvent;
import com.pm.contracts.rating.CustomerRatingUpdatedEvent;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RatingEventHandlerTest {

    @Mock
    private ProviderSearchRepository providerRepository;

    private RatingEventHandler handler;

    private UUID providerId;
    private UUID mediaId;
    private ProviderSearchDocument existingProvider;

    private ProviderSearchDocument.ServiceSearchItem service;

    @BeforeEach
    void setUp() {
        handler = new RatingEventHandler(providerRepository);

        providerId = UUID.randomUUID();
        mediaId = UUID.randomUUID();

        service = new ProviderSearchDocument.ServiceSearchItem(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Electrical Installation",
                UUID.randomUUID(),
                "Electrical Services",
                new BigDecimal("25000.00"),
                true,
                "ONSITE"
        );

        existingProvider = new ProviderSearchDocument(
                providerId,
                "Newton Electrical",
                "Electrical installation and repairs",
                8,
                "Abuja, FCT",
                "12 Example Street",
                "Opposite Example Junction",
                "Abuja",
                "FCT",
                "Nigeria",
                "NG",
                "900001",
                "Near Example Market",
                new BigDecimal("9.0765"),
                new BigDecimal("7.3986"),
                new BigDecimal("4.50"),
                12,
                true,
                mediaId,
                List.of(service)
        );
    }

    @Test
    void handleCustomerRated_shouldUpdateRatingAndPreserveAllProviderData() {
        when(providerRepository.findByProviderId(providerId))
                .thenReturn(Optional.of(existingProvider));

        CustomerRatedEvent event = new CustomerRatedEvent(
                UUID.randomUUID(),
                1,
                Instant.now(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                providerId,
                UUID.randomUUID(),
                5,
                4.75,
                13L
        );

        handler.handle(event);

        ProviderSearchDocument saved = captureSavedProvider();

        assertEquals(new BigDecimal("4.75"), saved.getRating());
        assertEquals(13, saved.getReviewCount());

        assertProviderDataPreserved(saved);
    }

    @Test
    void handleCustomerRatingUpdated_shouldUpdateRatingAndPreserveAllProviderData() {
        when(providerRepository.findByProviderId(providerId))
                .thenReturn(Optional.of(existingProvider));

        CustomerRatingUpdatedEvent event =
                new CustomerRatingUpdatedEvent(
                        UUID.randomUUID(),
                        1,
                        Instant.now(),
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        providerId,
                        UUID.randomUUID(),
                        3,
                        4.25,
                        10L
                );

        handler.handle(event);

        ProviderSearchDocument saved = captureSavedProvider();

        assertEquals(new BigDecimal("4.25"), saved.getRating());
        assertEquals(10, saved.getReviewCount());

        assertProviderDataPreserved(saved);
    }

    @Test
    void handleCustomerRatingDeleted_shouldUpdateRatingAndPreserveAllProviderData() {
        when(providerRepository.findByProviderId(providerId))
                .thenReturn(Optional.of(existingProvider));

        CustomerRatingDeletedEvent event =
                new CustomerRatingDeletedEvent(
                        UUID.randomUUID(),
                        1,
                        Instant.now(),
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        providerId,
                        UUID.randomUUID(),
                        4,
                        4.25,
                        11L
                );

        handler.handle(event);

        ProviderSearchDocument saved = captureSavedProvider();

        assertEquals(new BigDecimal("4.25"), saved.getRating());
        assertEquals(11, saved.getReviewCount());

        assertProviderDataPreserved(saved);
    }

    @Test
    void handleRatingEvent_shouldHandleNullRatingSummaryValues() {
        when(providerRepository.findByProviderId(providerId))
                .thenReturn(Optional.of(existingProvider));

        CustomerRatedEvent event = new CustomerRatedEvent(
                UUID.randomUUID(),
                1,
                Instant.now(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                providerId,
                UUID.randomUUID(),
                5,
                null,
                null
        );

        handler.handle(event);

        ProviderSearchDocument saved = captureSavedProvider();

        assertNull(saved.getRating());
        assertEquals(0, saved.getReviewCount());

        assertProviderDataPreserved(saved);
    }

    @Test
    void handleRatingEvent_shouldFailWhenProviderDocumentDoesNotExist() {
        when(providerRepository.findByProviderId(providerId))
                .thenReturn(Optional.empty());

        CustomerRatedEvent event = new CustomerRatedEvent(
                UUID.randomUUID(),
                1,
                Instant.now(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                providerId,
                UUID.randomUUID(),
                5,
                4.75,
                13L
        );

        assertThrows(
                IllegalStateException.class,
                () -> handler.handle(event)
        );
    }

    private ProviderSearchDocument captureSavedProvider() {
        ArgumentCaptor<ProviderSearchDocument> captor =
                ArgumentCaptor.forClass(ProviderSearchDocument.class);

        verify(providerRepository).save(captor.capture());

        return captor.getValue();
    }

    private void assertProviderDataPreserved(
            ProviderSearchDocument saved
    ) {
        // Provider identity and profile
        assertEquals(providerId, saved.getProviderId());
        assertEquals("Newton Electrical", saved.getProviderName());
        assertEquals(
                "Electrical installation and repairs",
                saved.getDescription()
        );
        assertEquals(8, saved.getYearsOfExperience());

        // Legacy and structured location
        assertEquals("Abuja, FCT", saved.getLocation());
        assertEquals("12 Example Street", saved.getAddressLine1());
        assertEquals("Opposite Example Junction", saved.getAddressLine2());
        assertEquals("Abuja", saved.getCity());
        assertEquals("FCT", saved.getState());
        assertEquals("Nigeria", saved.getCountry());
        assertEquals("NG", saved.getCountryCode());
        assertEquals("900001", saved.getPostalCode());
        assertEquals("Near Example Market", saved.getLandmark());
        assertEquals(
                new BigDecimal("9.0765"),
                saved.getLatitude()
        );
        assertEquals(
                new BigDecimal("7.3986"),
                saved.getLongitude()
        );

        // Other search projection data
        assertEquals(mediaId, saved.getProfilePhotoMediaId());
        assertEquals(List.of(service), saved.getServices());
        assertEquals(new BigDecimal("25000.00"), saved.getStartingPrice());
        assertEquals(true, saved.isVerified());
    }
}