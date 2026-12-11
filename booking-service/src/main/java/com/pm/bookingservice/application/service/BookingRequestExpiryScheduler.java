package com.pm.bookingservice.application.service;

import com.pm.bookingservice.application.event.BookingEventFactory;
import com.pm.bookingservice.application.event.DomainEventPublisher;
import com.pm.bookingservice.domain.model.Booking;
import com.pm.bookingservice.domain.model.BookingStatus;
import com.pm.bookingservice.domain.model.BookingStatusHistory;
import com.pm.bookingservice.domain.repository.BookingRepository;
import com.pm.bookingservice.domain.repository.BookingStatusHistoryRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Component
public class BookingRequestExpiryScheduler {

    private static final Logger log =
            LoggerFactory.getLogger(BookingRequestExpiryScheduler.class);

    private static final Duration REQUEST_EXPIRY =
            Duration.ofHours(24);

    private static final UUID SYSTEM_ACTOR_ID =
            new UUID(0L, 0L);

    private static final String EXPIRY_NOTE =
            "Booking automatically expired because the provider "
                    + "did not respond within 24 hours";

    private final BookingRepository bookingRepository;

    private final BookingStatusHistoryRepository statusHistoryRepository;

    private final DomainEventPublisher eventPublisher;

    private final BookingEventFactory bookingEventFactory;

    public BookingRequestExpiryScheduler(
            BookingRepository bookingRepository,
            BookingStatusHistoryRepository statusHistoryRepository,
            DomainEventPublisher eventPublisher,
            BookingEventFactory bookingEventFactory
    ) {
        this.bookingRepository = bookingRepository;
        this.statusHistoryRepository = statusHistoryRepository;
        this.eventPublisher = eventPublisher;
        this.bookingEventFactory = bookingEventFactory;
    }

    @Scheduled(
            fixedDelayString = "${booking.expiry.scan-delay:60000}"
    )
    @Transactional
    public void expireUnansweredBookings() {

        Instant cutoff = Instant.now().minus(REQUEST_EXPIRY);

        List<Booking> expiredCandidates =
                bookingRepository
                        .findTop100ByStatusAndCreatedAtLessThanEqualOrderByCreatedAtAsc(
                                BookingStatus.REQUESTED,
                                cutoff
                        );

        if (expiredCandidates.isEmpty()) {
            return;
        }

        int expiredCount = 0;

        for (Booking booking : expiredCandidates) {

            BookingStatus previousStatus =
                    booking.getStatus();

            /*
             * The domain transition checks REQUESTED again.
             * If the state is no longer eligible, it cannot expire.
             */
            booking.expire();

            bookingRepository.save(booking);

            statusHistoryRepository.save(
                    BookingStatusHistory.create(
                            booking.getId(),
                            BookingStatus.EXPIRED,
                            SYSTEM_ACTOR_ID,
                            EXPIRY_NOTE
                    )
            );

            eventPublisher.publish(
                    bookingEventFactory.statusChanged(
                            booking,
                            previousStatus
                    )
            );

            expiredCount++;
        }

        log.info(
                "Expired {} unanswered booking requests",
                expiredCount
        );
    }
}
