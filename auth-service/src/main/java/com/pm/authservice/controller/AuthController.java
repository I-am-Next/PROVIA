package com.pm.authservice.controller;

import com.pm.authservice.dto.request.CompletePasswordResetRequest;
import com.pm.authservice.dto.request.GoogleLoginRequest;
import com.pm.authservice.dto.request.LoginRequest;
import com.pm.authservice.dto.request.LogoutRequest;
import com.pm.authservice.dto.request.PasswordResetRequest;
import com.pm.authservice.dto.request.RefreshTokenRequest;
import com.pm.authservice.dto.request.RegisterUserRequest;
import com.pm.authservice.dto.request.ResendEmailVerificationRequest;
import com.pm.authservice.dto.request.VerifyEmailRequest;
import com.pm.authservice.dto.response.ApiResponse;
import com.pm.authservice.dto.response.AuthResponse;
import com.pm.authservice.dto.response.RegistrationResponse;
import com.pm.authservice.facade.AuthFacade;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private static final String PASSWORD_RESET_REQUEST_MESSAGE =
            "If an eligible account exists for that email address, "
                    + "password reset instructions will be sent shortly.";

    private final AuthFacade authFacade;

    public AuthController(AuthFacade authFacade) {
        this.authFacade = authFacade;
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<RegistrationResponse>> register(
            @Valid @RequestBody RegisterUserRequest request
    ) {
        RegistrationResponse response = authFacade.register(request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response));
    }

    @PostMapping("/verify-email")
    public ResponseEntity<ApiResponse<String>> verifyEmail(
            @Valid @RequestBody VerifyEmailRequest request
    ) {
        authFacade.verifyEmail(request.token());

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Email verified successfully. You can now sign in."
                )
        );
    }

    @PostMapping("/resend-verification")
    public ResponseEntity<ApiResponse<String>> resendVerification(
            @Valid @RequestBody ResendEmailVerificationRequest request
    ) {
        authFacade.resendEmailVerification(request.email());

        return ResponseEntity.ok(
                ApiResponse.success(
                        "If the account exists and requires verification, "
                                + "a verification email will be sent shortly."
                )
        );
    }

    @PostMapping("/password-reset/request")
    public ResponseEntity<ApiResponse<String>> requestPasswordReset(
            @Valid @RequestBody PasswordResetRequest request,
            HttpServletRequest httpRequest
    ) {
        authFacade.requestPasswordReset(
                request.email(),
                httpRequest.getRemoteAddr()
        );

        return ResponseEntity.accepted()
                .body(ApiResponse.success(PASSWORD_RESET_REQUEST_MESSAGE));
    }

    @PostMapping("/password-reset/complete")
    public ResponseEntity<ApiResponse<String>> completePasswordReset(
            @Valid @RequestBody CompletePasswordResetRequest request,
            HttpServletRequest httpRequest
    ) {
        authFacade.completePasswordReset(
                request.token(),
                request.newPassword(),
                httpRequest.getRemoteAddr()
        );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Your password has been reset successfully. "
                                + "Please sign in again."
                )
        );
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(
            @Valid @RequestBody LoginRequest request
    ) {
        AuthResponse response = authFacade.login(request);

        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping("/google")
    public ResponseEntity<ApiResponse<AuthResponse>> googleLogin(
            @Valid @RequestBody GoogleLoginRequest request
    ) {
        AuthResponse response =
                authFacade.authenticateWithGoogle(request.idToken());

        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthResponse>> refresh(
            @Valid @RequestBody RefreshTokenRequest request
    ) {
        AuthResponse response = authFacade.refresh(request.refreshToken());

        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<String>> logout(
            @Valid @RequestBody LogoutRequest request
    ) {
        authFacade.logout(request.refreshToken());

        return ResponseEntity.ok(
                ApiResponse.success("Logged out successfully")
        );
    }

    @PostMapping("/logout-all")
    public ResponseEntity<ApiResponse<String>> logoutAll(
            @AuthenticationPrincipal String userId
    ) {
        authFacade.logoutAll(UUID.fromString(userId));

        return ResponseEntity.ok(
                ApiResponse.success("All sessions cleared")
        );
    }
}