package com.pm.bookingservice.infrastructure.client;

import com.pm.bookingservice.infrastructure.config.PaymentServiceFeignConfig;
import com.pm.bookingservice.integration.dto.EscrowResponse;
import com.pm.bookingservice.integration.dto.ReleaseMaterialsRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.UUID;

@FeignClient(
        name = "payment-service",
        url = "${payment-service.url}",
        path = "/api/internal/escrows",
        configuration = PaymentServiceFeignConfig.class
)
public interface PaymentServiceClient {

    @PostMapping("/{bookingId}/release-materials")
    EscrowResponse releaseMaterials(
            @PathVariable("bookingId") UUID bookingId,
            @RequestBody ReleaseMaterialsRequest request
    );

    @PostMapping("/{bookingId}/release-labour")
    EscrowResponse releaseLabour(
            @PathVariable("bookingId") UUID bookingId
    );
}
