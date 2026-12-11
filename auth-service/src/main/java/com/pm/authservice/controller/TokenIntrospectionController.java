package com.pm.authservice.controller;

import com.pm.authservice.dto.request.TokenIntrospectionRequest;
import com.pm.authservice.dto.response.ApiResponse;
import com.pm.authservice.dto.response.TokenIntrospectionResponse;
import com.pm.authservice.service.AuthTokenIntrospectionService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/internal/v1/tokens")
@PreAuthorize("hasRole('INTERNAL_SERVICE')")
public class TokenIntrospectionController {

    private final AuthTokenIntrospectionService introspectionService;

    public TokenIntrospectionController(
            AuthTokenIntrospectionService introspectionService
    ) {
        this.introspectionService = introspectionService;
    }

    @PostMapping("/introspect")
    public ResponseEntity<ApiResponse<TokenIntrospectionResponse>> introspect(
            @Valid @RequestBody TokenIntrospectionRequest request
    ) {
        TokenIntrospectionResponse response =
                introspectionService.introspect(request.token());

        return ResponseEntity.ok(
                ApiResponse.success(response)
        );
    }
}