package com.pm.providerservice.api.dto.request;

import com.pm.providerservice.domain.ServiceMode;
import jakarta.validation.constraints.DecimalMin;

import java.math.BigDecimal;

public record UpdateProviderServiceRequest(

        @DecimalMin(
                value = "0.0",
                inclusive = false
        )
        BigDecimal price,

        ServiceMode serviceMode

) {

        // Backward-compatible constructor.
        public UpdateProviderServiceRequest(
                BigDecimal price
        ) {
                this(
                        price,
                        null
                );
        }
}
