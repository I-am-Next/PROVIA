package com.pm.providerservice.exception;

public class CredentialNotFoundException extends ApiException {

    public CredentialNotFoundException() {
        super(
                "CREDENTIAL_NOT_FOUND",
                "The requested credential was not found"
        );
    }
}