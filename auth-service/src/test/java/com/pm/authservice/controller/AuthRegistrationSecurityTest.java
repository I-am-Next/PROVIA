package com.pm.authservice.controller;

import com.pm.authservice.dto.request.RegisterUserRequest;
import com.pm.authservice.dto.request.RegistrationRole;
import com.pm.authservice.dto.response.RegistrationResponse;
import com.pm.authservice.facade.AuthFacade;
import com.pm.authservice.util.JwtUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.argThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
class AuthRegistrationSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthFacade authFacade;

    /*
     * JwtUtil is mocked to satisfy security-related dependencies
     * if they are included in the test application context.
     */
    @MockitoBean
    private JwtUtil jwtUtil;

    private RegistrationResponse registrationResponse() {
        return new RegistrationResponse(
                UUID.randomUUID(),
                "jane@example.com",
                true,
                "Registration successful. Please verify your email before signing in."
        );
    }

    @ParameterizedTest
    @EnumSource(RegistrationRole.class)
    void register_shouldAcceptLegacyRegistrationRoles(
            RegistrationRole role
    ) throws Exception {

        when(authFacade.register(any(RegisterUserRequest.class)))
                .thenReturn(registrationResponse());

        String requestBody = """
                {
                    "fullName": "Jane Doe",
                    "email": "jane@example.com",
                    "password": "test-password-123",
                    "role": "%s"
                }
                """.formatted(role.name());

        mockMvc.perform(
                        post("/api/v1/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody)
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.userId").exists())
                .andExpect(jsonPath("$.data.email")
                        .value("jane@example.com"))
                .andExpect(jsonPath("$.data.verificationRequired")
                        .value(true))
                .andExpect(jsonPath("$.data.message")
                        .value("Registration successful. Please verify your email before signing in."))
                .andExpect(jsonPath("$.data.accessToken").doesNotExist())
                .andExpect(jsonPath("$.data.refreshToken").doesNotExist());

        verify(authFacade).register(
                argThat(request -> request.role() == role)
        );
    }

    @Test
    void register_shouldAcceptMissingLegacyRole() throws Exception {

        when(authFacade.register(any(RegisterUserRequest.class)))
                .thenReturn(registrationResponse());

        String requestBody = """
                {
                    "fullName": "Jane Doe",
                    "email": "jane@example.com",
                    "password": "test-password-123"
                }
                """;

        mockMvc.perform(
                        post("/api/v1/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody)
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.verificationRequired")
                        .value(true));

        verify(authFacade).register(
                argThat(request -> request.role() == null)
        );
    }

    @Test
    void register_shouldRejectAdminRole() throws Exception {

        String requestBody = """
                {
                    "fullName": "Unauthorized Admin",
                    "email": "attacker@example.com",
                    "password": "test-password-123",
                    "role": "ADMIN"
                }
                """;

        mockMvc.perform(
                        post("/api/v1/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody)
                )
                .andExpect(status().isBadRequest());

        verify(authFacade, never())
                .register(any(RegisterUserRequest.class));
    }

    @Test
    void register_shouldRejectMissingFullName() throws Exception {

        String requestBody = """
                {
                    "email": "jane@example.com",
                    "password": "test-password-123"
                }
                """;

        mockMvc.perform(
                        post("/api/v1/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody)
                )
                .andExpect(status().isBadRequest());

        verify(authFacade, never())
                .register(any(RegisterUserRequest.class));
    }

    @Test
    void register_shouldRejectInvalidEmail() throws Exception {

        String requestBody = """
                {
                    "fullName": "Jane Doe",
                    "email": "invalid-email",
                    "password": "test-password-123"
                }
                """;

        mockMvc.perform(
                        post("/api/v1/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody)
                )
                .andExpect(status().isBadRequest());

        verify(authFacade, never())
                .register(any(RegisterUserRequest.class));
    }

    @Test
    void register_shouldRejectMissingPassword() throws Exception {

        String requestBody = """
                {
                    "fullName": "Jane Doe",
                    "email": "jane@example.com"
                }
                """;

        mockMvc.perform(
                        post("/api/v1/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody)
                )
                .andExpect(status().isBadRequest());

        verify(authFacade, never())
                .register(any(RegisterUserRequest.class));
    }
}
