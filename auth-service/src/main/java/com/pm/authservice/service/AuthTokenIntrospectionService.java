package com.pm.authservice.service;

import com.pm.authservice.dto.response.TokenIntrospectionResponse;

public interface AuthTokenIntrospectionService {

    TokenIntrospectionResponse introspect(String token);
}