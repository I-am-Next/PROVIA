package com.pm.mediastorage.infrastructure.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.UUID;

@Component
public class BookingMediaAuthorizationClient {

    private final RestClient restClient;
    private final String internalServiceKey;

    public BookingMediaAuthorizationClient(
            RestClient.Builder builder,
            @Value("${services.booking.base-url}") String bookingBaseUrl,
            @Value("${services.booking.internal-service-key}") String internalServiceKey
    ) {
        this.restClient = builder
                .baseUrl(bookingBaseUrl)
                .build();

        this.internalServiceKey = internalServiceKey;
    }

    public boolean canAccess(
            UUID bookingId,
            UUID mediaId,
            UUID userId
    ) {

        try {
            restClient.get()
                    .uri(
                            "/internal/bookings/{bookingId}/media/{mediaId}/access?userId={userId}",
                            bookingId,
                            mediaId,
                            userId
                    )
                    .header(
                            "X-Internal-Service-Key",
                            internalServiceKey
                    )
                    .retrieve()
                    .onStatus(
                            HttpStatusCode::is4xxClientError,
                            (request, response) -> {
                                throw new AccessDeniedException();
                            }
                    )
                    .toBodilessEntity();

            return true;

        } catch (AccessDeniedException exception) {
            return false;

        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().value() == 403
                    || exception.getStatusCode().value() == 404) {
                return false;
            }
            throw exception;
        }
    }

    private static class AccessDeniedException
            extends RuntimeException {
    }
}