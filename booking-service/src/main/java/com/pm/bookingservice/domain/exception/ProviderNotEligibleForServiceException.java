package com.pm.bookingservice.domain.exception;

public class ProviderNotEligibleForServiceException
        extends BookingException {

    public ProviderNotEligibleForServiceException(String message) {
        super(message);
    }
}
