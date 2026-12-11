package com.pm.bookingservice.application.service;

import com.pm.bookingservice.application.dto.request.BookingAddressRequest;
import com.pm.bookingservice.application.dto.request.CreateBookingRequest;
import com.pm.bookingservice.application.event.BookingEventFactory;
import com.pm.bookingservice.application.event.DomainEventPublisher;
import com.pm.bookingservice.domain.exception.ProviderNotEligibleForServiceException;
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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProviderEligibilityBookingTest {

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
    private UUID skillA;
    private UUID skillB;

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
        skillA = UUID.randomUUID();
        skillB = UUID.randomUUID();

        when(securityService.getAuthenticatedUserId())
                .thenReturn(customerId);

        when(repository.save(any()))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void shouldRejectBookingWhenProviderHasNoVerifiedRequiredSkill() {

        arrangeService(
                "VERIFIED",
                true,
                true,
                true,
                "ANY",
                List.of(skillA, skillB),
                List.of(),
                List.of(skillA, skillB)
        );

        assertRejected();

        verify(repository, never()).save(any());
        verifyNoInteractions(publisher, bookingEventFactory);
    }

    @Test
    void shouldRejectBookingWhenProviderVerificationIsSuspended() {

        arrangeService(
                "SUSPENDED",
                true,
                true,
                true,
                "ANY",
                List.of(skillA),
                List.of(skillA),
                List.of()
        );

        assertRejected();

        verify(repository, never()).save(any());
        verifyNoInteractions(publisher, bookingEventFactory);
    }

    @Test
    void shouldAcceptBookingWhenAnyRequirementIsSatisfied() {

        arrangeService(
                "VERIFIED",
                true,
                true,
                true,
                "ANY",
                List.of(skillA, skillB),
                List.of(skillA),
                List.of(skillB)
        );

        assertDoesNotThrow(
                () -> bookingService.createBooking(createRequest())
        );

        verify(repository).save(any());
    }

    @Test
    void shouldRejectBookingWhenAllRequirementsAreNotSatisfied() {

        arrangeService(
                "VERIFIED",
                true,
                true,
                true,
                "ALL",
                List.of(skillA, skillB),
                List.of(skillA),
                List.of(skillB)
        );

        assertRejected();

        verify(repository, never()).save(any());
        verifyNoInteractions(publisher, bookingEventFactory);
    }

    @Test
    void shouldAcceptBookingWhenEveryAllRequirementIsSatisfied() {

        arrangeService(
                "VERIFIED",
                true,
                true,
                true,
                "ALL",
                List.of(skillA, skillB),
                List.of(skillA, skillB),
                List.of()
        );

        assertDoesNotThrow(
                () -> bookingService.createBooking(createRequest())
        );

        verify(repository).save(any());
    }

    @Test
    void shouldRejectBookingWhenProviderServiceIsInactive() {

        arrangeService(
                "VERIFIED",
                true,
                false,
                true,
                "ANY",
                List.of(skillA),
                List.of(skillA),
                List.of()
        );

        assertRejected();

        verify(repository, never()).save(any());
    }

    @Test
    void shouldAllowBookingWhenProviderIsNotAcceptingBookings() {

        arrangeService(
                "VERIFIED",
                false,
                true,
                true,
                "ANY",
                List.of(skillA),
                List.of(skillA),
                List.of()
        );

        assertDoesNotThrow(
                () -> bookingService.createBooking(createRequest())
        );

        verify(repository).save(any());
    }

    @Test
    void shouldRejectBookingWhenProviderAccountIsDeactivated() {

        arrangeService(
                "VERIFIED",
                true,
                true,
                false,
                "ANY",
                List.of(skillA),
                List.of(skillA),
                List.of()
        );

        assertRejected();

        verify(repository, never()).save(any());
    }

    private void arrangeService(
            String verificationStatus,
            boolean acceptingBookings,
            boolean serviceActive,
            boolean accountActive,
            String rule,
            List<UUID> required,
            List<UUID> verified,
            List<UUID> missing
    ) {
        when(providerClient.getService(providerServiceId))
                .thenReturn(response(
                        verificationStatus,
                        acceptingBookings,
                        serviceActive,
                        accountActive,
                        rule,
                        required,
                        verified,
                        missing
                ));
    }

    private ProviderServiceDetailsResponse response(
            String verificationStatus,
            boolean acceptingBookings,
            boolean serviceActive,
            boolean accountActive,
            String rule,
            List<UUID> required,
            List<UUID> verified,
            List<UUID> missing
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
                serviceActive,
                acceptingBookings,
                verificationStatus,
                accountActive,
                true,
                rule,
                required,
                verified,
                missing,
                "Provider qualification check"
        );
    }

    private void assertRejected() {
        assertThrows(
                ProviderNotEligibleForServiceException.class,
                () -> bookingService.createBooking(createRequest())
        );

        verifyNoInteractions(publisher, bookingEventFactory);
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