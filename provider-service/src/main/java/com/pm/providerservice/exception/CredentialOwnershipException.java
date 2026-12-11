package com.pm.providerservice.exception;

public class CredentialOwnershipException extends ApiException {

    public CredentialOwnershipException() {
        super(
                "CREDENTIAL_OWNERSHIP_VIOLATION",
                "You are not allowed to access this credential"
        );
    }
}
