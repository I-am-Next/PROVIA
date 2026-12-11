package com.pm.authservice.exception;

public class GoogleAccountLinkRequiredException extends ApiException {

    public GoogleAccountLinkRequiredException() {
        super(
                "GOOGLE_ACCOUNT_LINK_REQUIRED",
                "An account with this email already exists. "
                        + "Sign in using your existing method before "
                        + "linking Google."
        );
    }
}