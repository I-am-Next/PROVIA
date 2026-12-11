package com.pm.bookingservice.presentation.controller.internal;

import com.pm.bookingservice.application.dto.response.internal.InternalBookingResponse;
import com.pm.bookingservice.application.service.InternalBookingService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/internal/bookings")
public class InternalBookingController {

    private final InternalBookingService internalBookingService;

    public InternalBookingController(
            InternalBookingService internalBookingService
    ) {
        this.internalBookingService = internalBookingService;
    }

    @GetMapping("/{bookingId}")
    public InternalBookingResponse getBooking(
            @PathVariable UUID bookingId
    ) {
        return internalBookingService.getBooking(bookingId);
    }

    @GetMapping("/{bookingId}/media/{mediaId}/access")
    public ResponseEntity<Void> checkMediaAccess(
            @PathVariable UUID bookingId,
            @PathVariable UUID mediaId,
            @RequestParam UUID userId
    ) {

        boolean allowed =
                internalBookingService.canUserAccessBookingMedia(
                        bookingId,
                        mediaId,
                        userId
                );

        if (!allowed) {
            return ResponseEntity.status(403).build();
        }

        return ResponseEntity.noContent().build();
    }
}