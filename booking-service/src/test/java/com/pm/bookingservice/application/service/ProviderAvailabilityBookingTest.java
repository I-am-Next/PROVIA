package com.pm.bookingservice.application.service;

import com.pm.bookingservice.application.dto.request.BookingAddressRequest;
import com.pm.bookingservice.application.dto.request.CreateBookingRequest;
import com.pm.bookingservice.application.event.BookingEventFactory;
import com.pm.bookingservice.application.event.DomainEventPublisher;
import com.pm.bookingservice.domain.repository.BookingRepository;
import com.pm.bookingservice.domain.repository.BookingStatusHistoryRepository;
import com.pm.bookingservice.domain.repository.quote.BookingQuoteRepository;
import com.pm.bookingservice.infrastructure.client.PaymentServiceClient;
import com.pm.bookingservice.infrastructure.client.ProviderServiceClient;
import com.pm.bookingservice.infrastructure.client.UserServiceClient;
import com.pm.bookingservice.integration.dto.ProviderServiceDetailsResponse;
import com.pm.bookingservice.security.SecurityService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProviderAvailabilityBookingTest {

    @Mock
    private BookingRepository repository;

    @Mock
    private ProviderServiceClient providerClient;

    @Mock
    private SecurityService securityService;

    @Mock
    private DomainEventPublisher publisher;

    @Mock
    private BookingQuoteRepository bookingQuoteRepository;

    @Mock
    private BookingStatusHistoryRepository statusHistoryRepository;

    @Mock
    private PaymentServiceClient paymentServiceClient;

    @Mock
    private BookingEventFactory bookingEventFactory;

    @Mock
    private UserServiceClient userServiceClient;

    private BookingServiceImpl bookingService;

    private UUID customerId;
    private UUID providerServiceId;
    private UUID requiredSkillId;

    @BeforeEach
    void setUp() {
        bookingService = new BookingServiceImpl(
                repository,
                providerClient,
                securityService,
                publisher,
                bookingQuoteRepository,
                statusHistoryRepository,
                paymentServiceClient,
                bookingEventFactory,
                userServiceClient
        );

        customerId = UUID.randomUUID();
        providerServiceId = UUID.randomUUID();
        requiredSkillId = UUID.randomUUID();

        when(securityService.getAuthenticatedUserId())
                .thenReturn(customerId);

        when(repository.save(any()))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void shouldAllowBookingWhenProviderIsNotAcceptingBookings() {

        when(providerClient.getService(providerServiceId))
                .thenReturn(createProviderServiceResponse(false));

        assertDoesNotThrow(
                () -> bookingService.createBooking(createRequest())
        );

        verify(providerClient).getService(providerServiceId);
        verify(repository).save(any());
        verify(statusHistoryRepository).save(any());
        verify(publisher).publish(any());
    }

    private ProviderServiceDetailsResponse createProviderServiceResponse(
            boolean acceptingBookings
    ) {
        return new ProviderServiceDetailsResponse(
                providerServiceId,
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Plumbing",
                "Plumbing repairs",
                "Home Services",
                new BigDecimal("50000"),
                true,
                acceptingBookings,
                "VERIFIED",
                true,
                true,
                "ANY",
                List.of(requiredSkillId),
                List.of(requiredSkillId),
                List.of(),
                null
        );
    }

    private CreateBookingRequest createRequest() {
        LocalDateTime start = LocalDateTime.now().plusDays(2);

        return new CreateBookingRequest(
                providerServiceId,
                new BookingAddressRequest(
                        "12 Example Street",
                        null,
                        "Abuja",
                        "FCT",
                        null,
                        "Nigeria"
                ),
                "Repair a leaking pipe",
                "Please call before arrival",
                start,
                start.plusHours(2),
                List.of()
        );
    }
}