package com.pm.authservice.service;

import com.pm.authservice.dto.GoogleIdentityClaims;

public interface GoogleOidcTokenValidator {

    GoogleIdentityClaims validate(String idToken);
}