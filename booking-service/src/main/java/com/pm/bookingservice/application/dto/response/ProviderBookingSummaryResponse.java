package com.pm.bookingservice.application.dto.response;

public record ProviderBookingSummaryResponse(

        long total,

        long newRequests,

        long awaitingQuote,

        long quoted,

        long inProgress,

        long completed,

        long rejected,

        long cancelled

) {
}
