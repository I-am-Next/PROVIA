package com.pm.providerservice.exception;

public class MediaValidationException extends ApiException {

    public MediaValidationException(String message) {
        super(
                "MEDIA_VALIDATION_FAILED",
                message
        );
    }
}