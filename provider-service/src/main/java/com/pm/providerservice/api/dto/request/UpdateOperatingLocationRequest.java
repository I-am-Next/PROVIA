package com.pm.providerservice.api.dto.request;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record UpdateOperatingLocationRequest(

        @NotBlank(message = "Address line 1 is required")
        @Size(max = 255)
        String addressLine1,

        @Size(max = 255)
        String addressLine2,

        @NotBlank(message = "City is required")
        @Size(max = 100)
        String city,

        @NotBlank(message = "State is required")
        @Size(max = 100)
        String state,

        @NotBlank(message = "Country is required")
        @Size(max = 100)
        String country,

        @NotBlank(message = "Country code is required")
        @Pattern(
                regexp = "^[A-Za-z]{2}$",
                message = "Country code must be a two-letter ISO code"
        )
        String countryCode,

        @Size(max = 30)
        String postalCode,

        @Size(max = 255)
        String landmark,

        @DecimalMin("-90.0")
        @DecimalMax("90.0")
        @Digits(integer = 3, fraction = 7)
        BigDecimal latitude,

        @DecimalMin("-180.0")
        @DecimalMax("180.0")
        @Digits(integer = 3, fraction = 7)
        BigDecimal longitude

) {

    @AssertTrue(message = "Latitude and longitude must either both be provided or both be omitted")
    public boolean isCoordinatesPairValid() {
        return (latitude == null && longitude == null)
                || (latitude != null && longitude != null);
    }
}