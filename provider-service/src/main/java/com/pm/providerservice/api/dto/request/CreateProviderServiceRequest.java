package com.pm.providerservice.api.dto.request;

import com.pm.providerservice.domain.ServiceMode;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public record CreateProviderServiceRequest(

        @NotNull
        UUID serviceItemId,

        @NotNull
        @DecimalMin(
                value = "0.0",
                inclusive = false
        )
        BigDecimal price,

        ServiceMode serviceMode

) {

        public CreateProviderServiceRequest {

                if (serviceMode == null) {
                        serviceMode = ServiceMode.ONSITE;
                }
        }

        // Backward-compatible constructor.
        public CreateProviderServiceRequest(
                UUID serviceItemId,
                BigDecimal price
        ) {
                this(
                        serviceItemId,
                        price,
                        ServiceMode.ONSITE
                );
        }
}
