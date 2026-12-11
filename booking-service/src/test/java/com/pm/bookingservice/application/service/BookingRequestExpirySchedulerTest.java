package com.pm.bookingservice.application.service;

import com.pm.bookingservice.application.event.BookingEventFactory;
import com.pm.bookingservice.application.event.DomainEventPublisher;
import com.pm.bookingservice.domain.event.BookingStatusChangedEvent;
import com.pm.bookingservice.domain.model.Booking;
import com.pm.bookingservice.domain.model.BookingAddress;
import com.pm.bookingservice.domain.model.BookingStatus;
import com.pm.bookingservice.domain.model.BookingStatusHistory;
import com.pm.bookingservice.domain.repository.BookingRepository;
import com.pm.bookingservice.domain.repository.BookingStatusHistoryRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingRequestExpirySchedulerTest {

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private BookingStatusHistoryRepository statusHistoryRepository;

    @Mock
    private DomainEventPublisher eventPublisher;

    private BookingEventFactory eventFactory;

    private BookingRequestExpiryScheduler scheduler;

    private Booking booking;

    private UUID bookingId;

    @BeforeEach
    void setUp() throws Exception {

        eventFactory = new BookingEventFactory();

        scheduler = new BookingRequestExpiryScheduler(
                bookingRepository,
                statusHistoryRepository,
                eventPublisher,
                eventFactory
        );

        bookingId = UUID.randomUUID();

        booking = Booking.create(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Plumbing Repair",
                new BigDecimal("50000.00"),
                "Repair leaking pipe",
                null,
                new BookingAddress(
                        "12 Example Street",
                        null,
                        "Abuja",
                        "FCT",
                        null,
                        "Nigeria"
                ),
                LocalDateTime.now().plusDays(2),
                LocalDateTime.now().plusDays(2).plusHours(2)
        );

        setBookingId(booking, bookingId);
    }

    @Test
    void shouldExpireEligibleRequestsAndPublishStatusEvent() {

        when(bookingRepository
                .findTop100ByStatusAndCreatedAtLessThanEqualOrderByCreatedAtAsc(
                        eq(BookingStatus.REQUESTED),
                        any(Instant.class)
                ))
                .thenReturn(List.of(booking));

        scheduler.expireUnansweredBookings();

        assertEquals(
                BookingStatus.EXPIRED,
                booking.getStatus()
        );

        assertNotNull(booking.getTerminalAt());

        verify(bookingRepository).save(booking);

        ArgumentCaptor<BookingStatusHistory> historyCaptor =
                ArgumentCaptor.forClass(BookingStatusHistory.class);

        verify(statusHistoryRepository).save(historyCaptor.capture());

        BookingStatusHistory history = historyCaptor.getValue();

        assertEquals(bookingId, history.getBookingId());
        assertEquals(BookingStatus.EXPIRED, history.getStatus());
        assertNotNull(history.getChangedBy());
        assertNotNull(history.getChangedAt());

        ArgumentCaptor<BookingStatusChangedEvent> eventCaptor =
                ArgumentCaptor.forClass(BookingStatusChangedEvent.class);

        verify(eventPublisher).publish(eventCaptor.capture());

        BookingStatusChangedEvent event = eventCaptor.getValue();

        assertEquals(bookingId, event.bookingId());
        assertEquals(BookingStatus.REQUESTED, event.previousStatus());
        assertEquals(BookingStatus.EXPIRED, event.currentStatus());
    }

    @Test
    void shouldDoNothingWhenThereAreNoExpiredRequests() {

        when(bookingRepository
                .findTop100ByStatusAndCreatedAtLessThanEqualOrderByCreatedAtAsc(
                        eq(BookingStatus.REQUESTED),
                        any(Instant.class)
                ))
                .thenReturn(List.of());

        scheduler.expireUnansweredBookings();

        verify(bookingRepository, never()).save(any(Booking.class));
        verifyNoInteractions(statusHistoryRepository);
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void shouldQueryOnlyRequestedBookings() {

        when(bookingRepository
                .findTop100ByStatusAndCreatedAtLessThanEqualOrderByCreatedAtAsc(
                        eq(BookingStatus.REQUESTED),
                        any(Instant.class)
                ))
                .thenReturn(List.of());

        scheduler.expireUnansweredBookings();

        verify(bookingRepository).findTop100ByStatusAndCreatedAtLessThanEqualOrderByCreatedAtAsc(
                eq(BookingStatus.REQUESTED),
                any(Instant.class)
        );
    }

    private void setBookingId(Booking target, UUID id)
            throws ReflectiveOperationException {

        Field field = Booking.class.getDeclaredField("id");

        field.setAccessible(true);

        field.set(target, id);
    }
}
