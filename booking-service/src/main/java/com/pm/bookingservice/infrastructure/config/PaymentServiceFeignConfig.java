package com.pm.bookingservice.infrastructure.config;

import feign.RequestInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;

public class PaymentServiceFeignConfig {

    private static final String INTERNAL_SERVICE_HEADER =
            "X-Internal-Service-Key";

    @Bean
    public RequestInterceptor paymentServiceRequestInterceptor(
            @Value("${internal.service-key}") String internalServiceKey
    ) {
        if (internalServiceKey == null || internalServiceKey.isBlank()) {
            throw new IllegalStateException(
                    "INTERNAL_SERVICE_KEY must be configured for "
                            + "Booking Service to communicate with Payment Service."
            );
        }

        return requestTemplate ->
                requestTemplate.header(
                        INTERNAL_SERVICE_HEADER,
                        internalServiceKey
                );
    }
}
