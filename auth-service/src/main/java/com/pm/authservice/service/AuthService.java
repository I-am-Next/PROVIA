package com.pm.authservice.service;

import com.pm.authservice.dto.request.LoginRequest;
import com.pm.authservice.dto.request.RegisterUserRequest;
import com.pm.authservice.dto.response.AuthResponse;
import com.pm.authservice.dto.response.RegistrationResponse;

import java.util.UUID;

public interface AuthService {

    RegistrationResponse registerUser(RegisterUserRequest request);

    AuthResponse loginUser(LoginRequest request);

    AuthResponse authenticateWithGoogle(String idToken);

    AuthResponse refreshToken(String refreshToken);

    void logout(String refreshToken);

    void logoutAll(UUID userId);
}