package com.pm.authservice.facade;

import com.pm.authservice.dto.request.LoginRequest;
import com.pm.authservice.dto.request.RegisterUserRequest;
import com.pm.authservice.dto.response.AuthResponse;
import com.pm.authservice.dto.response.RegistrationResponse;
import com.pm.authservice.service.AuthService;
import com.pm.authservice.service.EmailVerificationService;
import com.pm.authservice.service.PasswordResetService;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class AuthFacade {

    private final AuthService authService;
    private final EmailVerificationService emailVerificationService;
    private final PasswordResetService passwordResetService;

    public AuthFacade(
            AuthService authService,
            EmailVerificationService emailVerificationService,
            PasswordResetService passwordResetService
    ) {
        this.authService = authService;
        this.emailVerificationService = emailVerificationService;
        this.passwordResetService = passwordResetService;
    }

    public RegistrationResponse register(RegisterUserRequest request) {
        return authService.registerUser(request);
    }

    public AuthResponse login(LoginRequest request) {
        return authService.loginUser(request);
    }

    public AuthResponse authenticateWithGoogle(String idToken) {
        return authService.authenticateWithGoogle(idToken);
    }

    public AuthResponse refresh(String refreshToken) {
        return authService.refreshToken(refreshToken);
    }

    public void verifyEmail(String token) {
        emailVerificationService.verify(token);
    }

    public void resendEmailVerification(String email) {
        emailVerificationService.resend(email);
    }

    public void requestPasswordReset(String email, String sourceIp) {
        passwordResetService.requestPasswordReset(email, sourceIp);
    }

    public void completePasswordReset(
            String token,
            String newPassword,
            String sourceIp
    ) {
        passwordResetService.completePasswordReset(
                token,
                newPassword,
                sourceIp
        );
    }

    public void logout(String refreshToken) {
        authService.logout(refreshToken);
    }

    public void logoutAll(UUID userId) {
        authService.logoutAll(userId);
    }
}