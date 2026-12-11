package com.pm.userservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pm.userservice.api.dto.DeviceTokenRequest;
import com.pm.userservice.api.dto.UserLocationUpdateRequest;
import com.pm.userservice.api.dto.UserProfileResponse;
import com.pm.userservice.api.dto.UserProfileUpdateRequest;
import com.pm.userservice.application.service.DeviceTokenService;
import com.pm.userservice.application.service.UserProfileService;
import com.pm.userservice.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.Instant;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserProfileController.class)
@Import(SecurityConfig.class)
class UserProfileControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserProfileService userProfileService;

    @MockitoBean
    private DeviceTokenService deviceTokenService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    private static final Instant ISSUED_AT =
            Instant.parse("2026-01-01T00:00:00Z");

    private static final Instant EXPIRES_AT =
            Instant.parse("2026-01-01T01:00:00Z");

    private RequestPostProcessor authenticatedAs(String subject) {
        return jwt().jwt(jwt -> {
            jwt.tokenValue("test-token");
            jwt.subject(subject);
            jwt.issuedAt(ISSUED_AT);
            jwt.expiresAt(EXPIRES_AT);
        });
    }

    @Test
    void getMyProfile_usesJwtSubject() throws Exception {

        String authUserId = "auth-user-123";

        UserProfileResponse response =
                new UserProfileResponse(
                        1L,
                        authUserId,
                        "user@example.com",
                        "Emmanuel",
                        "Nde",
                        "08012345678",
                        Instant.parse("2026-01-01T00:00:00Z"),
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null
                );

        when(userProfileService.getMyProfile(authUserId))
                .thenReturn(response);

        mockMvc.perform(
                        get("/api/v1/users/me")
                                .with(authenticatedAs(authUserId))
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.authUserId")
                                .value(authUserId)
                )
                .andExpect(
                        jsonPath("$.email")
                                .value("user@example.com")
                )
                .andExpect(
                        jsonPath("$.firstName")
                                .value("Emmanuel")
                )
                .andExpect(
                        jsonPath("$.lastName")
                                .value("Nde")
                )
                .andExpect(
                        jsonPath("$.phone")
                                .value("08012345678")
                );

        verify(userProfileService)
                .getMyProfile(authUserId);
    }

    @Test
    void updateMyProfile_usesJwtSubject() throws Exception {

        String authUserId = "auth-user-123";

        UserProfileUpdateRequest request =
                new UserProfileUpdateRequest(
                        "Emmanuel",
                        "Nde",
                        "08012345678"
                );

        UserProfileResponse response =
                new UserProfileResponse(
                        1L,
                        authUserId,
                        "user@example.com",
                        "Emmanuel",
                        "Nde",
                        "08012345678",
                        Instant.parse("2026-01-01T00:00:00Z"),
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null
                );

        when(
                userProfileService.updateMyProfile(
                        eq(authUserId),
                        any(UserProfileUpdateRequest.class)
                )
        ).thenReturn(response);

        mockMvc.perform(
                        put("/api/v1/users/me")
                                .with(authenticatedAs(authUserId))
                                .contentType("application/json")
                                .content(
                                        objectMapper.writeValueAsString(request)
                                )
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.authUserId")
                                .value(authUserId)
                )
                .andExpect(
                        jsonPath("$.firstName")
                                .value("Emmanuel")
                )
                .andExpect(
                        jsonPath("$.lastName")
                                .value("Nde")
                )
                .andExpect(
                        jsonPath("$.phone")
                                .value("08012345678")
                );

        verify(userProfileService)
                .updateMyProfile(
                        eq(authUserId),
                        any(UserProfileUpdateRequest.class)
                );
    }

    @Test
    void registerDevice_usesJwtUserId() throws Exception {

        UUID userId = UUID.randomUUID();

        DeviceTokenRequest request =
                new DeviceTokenRequest(
                        "device-token",
                        "ANDROID"
                );

        mockMvc.perform(
                        post("/api/v1/users/me/devices")
                                .with(
                                        authenticatedAs(
                                                userId.toString()
                                        )
                                )
                                .contentType("application/json")
                                .content(
                                        objectMapper.writeValueAsString(
                                                request
                                        )
                                )
                )
                .andExpect(status().isOk());

        verify(deviceTokenService)
                .registerDevice(
                        eq(userId),
                        any(DeviceTokenRequest.class)
                );
    }

    @Test
    void removeDevice_usesJwtUserId() throws Exception {

        UUID userId = UUID.randomUUID();

        mockMvc.perform(
                        delete(
                                "/api/v1/users/me/devices/device-token"
                        )
                                .with(
                                        authenticatedAs(
                                                userId.toString()
                                        )
                                )
                )
                .andExpect(status().isNoContent());

        verify(deviceTokenService)
                .removeDevice(
                        userId,
                        "device-token"
                );
    }

    @Test
    void registerDevice_rejectsBlankDeviceToken()
            throws Exception {

        UUID userId = UUID.randomUUID();

        DeviceTokenRequest request =
                new DeviceTokenRequest(
                        "",
                        "ANDROID"
                );

        mockMvc.perform(
                        post("/api/v1/users/me/devices")
                                .with(
                                        authenticatedAs(
                                                userId.toString()
                                        )
                                )
                                .contentType("application/json")
                                .content(
                                        objectMapper.writeValueAsString(
                                                request
                                        )
                                )
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(deviceTokenService);
    }

    @Test
    void registerDevice_rejectsBlankDeviceType()
            throws Exception {

        UUID userId = UUID.randomUUID();

        DeviceTokenRequest request =
                new DeviceTokenRequest(
                        "device-token",
                        ""
                );

        mockMvc.perform(
                        post("/api/v1/users/me/devices")
                                .with(
                                        authenticatedAs(
                                                userId.toString()
                                        )
                                )
                                .contentType("application/json")
                                .content(
                                        objectMapper.writeValueAsString(
                                                request
                                        )
                                )
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(deviceTokenService);
    }


    @Test
    void updateMyLocation_usesJwtSubjectAndReturnsSavedLocation()
            throws Exception {

        String authUserId = "auth-user-123";

        UserLocationUpdateRequest request =
                new UserLocationUpdateRequest(
                        "Nigeria",
                        "FCT",
                        "Abuja",
                        "Gwarinpa",
                        9.0765,
                        7.3986
                );

        Instant updatedAt = Instant.parse("2026-11-03T12:00:00Z");

        UserProfileResponse response =
                new UserProfileResponse(
                        1L,
                        authUserId,
                        "user@example.com",
                        "Emmanuel",
                        "Nde",
                        "08012345678",
                        Instant.parse("2026-01-01T00:00:00Z"),
                        "Nigeria",
                        "FCT",
                        "Abuja",
                        "Gwarinpa",
                        9.0765,
                        7.3986,
                        updatedAt
                );

        when(
                userProfileService.updateMyLocation(
                        eq(authUserId),
                        any(UserLocationUpdateRequest.class)
                )
        ).thenReturn(response);

        mockMvc.perform(
                        put("/api/v1/users/me/location")
                                .with(authenticatedAs(authUserId))
                                .contentType("application/json")
                                .content(objectMapper.writeValueAsString(request))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authUserId").value(authUserId))
                .andExpect(jsonPath("$.country").value("Nigeria"))
                .andExpect(jsonPath("$.state").value("FCT"))
                .andExpect(jsonPath("$.city").value("Abuja"))
                .andExpect(jsonPath("$.area").value("Gwarinpa"))
                .andExpect(jsonPath("$.latitude").value(9.0765))
                .andExpect(jsonPath("$.longitude").value(7.3986))
                .andExpect(jsonPath("$.locationUpdatedAt").exists());

        verify(userProfileService).updateMyLocation(
                eq(authUserId),
                any(UserLocationUpdateRequest.class)
        );
    }

    @Test
    void updateMyLocation_rejectsBlankRequiredLocationFields()
            throws Exception {

        String authUserId = "auth-user-123";

        String invalidRequest = """
            {
                "country": "Nigeria",
                "state": "",
                "city": "Abuja",
                "area": "Gwarinpa",
                "latitude": 9.0765,
                "longitude": 7.3986
            }
            """;

        mockMvc.perform(
                        put("/api/v1/users/me/location")
                                .with(authenticatedAs(authUserId))
                                .contentType("application/json")
                                .content(invalidRequest)
                )
                .andExpect(status().isBadRequest());

        verify(userProfileService, never())
                .updateMyLocation(
                        eq(authUserId),
                        any(UserLocationUpdateRequest.class)
                );
    }

    @Test
    void updateMyLocation_rejectsLatitudeOutsideValidRange()
            throws Exception {

        String authUserId = "auth-user-123";

        String invalidRequest = """
            {
                "country": "Nigeria",
                "state": "FCT",
                "city": "Abuja",
                "area": "Gwarinpa",
                "latitude": 95.0,
                "longitude": 7.3986
            }
            """;

        mockMvc.perform(
                        put("/api/v1/users/me/location")
                                .with(authenticatedAs(authUserId))
                                .contentType("application/json")
                                .content(invalidRequest)
                )
                .andExpect(status().isBadRequest());

        verify(userProfileService, never())
                .updateMyLocation(
                        eq(authUserId),
                        any(UserLocationUpdateRequest.class)
                );
    }

    @Test
    void updateMyLocation_rejectsLongitudeOutsideValidRange()
            throws Exception {

        String authUserId = "auth-user-123";

        String invalidRequest = """
            {
                "country": "Nigeria",
                "state": "FCT",
                "city": "Abuja",
                "area": "Gwarinpa",
                "latitude": 9.0765,
                "longitude": 200.0
            }
            """;

        mockMvc.perform(
                        put("/api/v1/users/me/location")
                                .with(authenticatedAs(authUserId))
                                .contentType("application/json")
                                .content(invalidRequest)
                )
                .andExpect(status().isBadRequest());

        verify(userProfileService, never())
                .updateMyLocation(
                        eq(authUserId),
                        any(UserLocationUpdateRequest.class)
                );
    }

    @Test
    void updateMyLocation_acceptsManualLocationWithoutCoordinates()
            throws Exception {

        String authUserId = "auth-user-123";

        String request = """
            {
                "country": "Nigeria",
                "state": "Lagos",
                "city": "Lagos",
                "area": "Ikeja",
                "latitude": null,
                "longitude": null
            }
            """;

        UserProfileResponse response =
                new UserProfileResponse(
                        1L,
                        authUserId,
                        "user@example.com",
                        null,
                        null,
                        null,
                        Instant.parse("2026-01-01T00:00:00Z"),
                        "Nigeria",
                        "Lagos",
                        "Lagos",
                        "Ikeja",
                        null,
                        null,
                        Instant.parse("2026-11-03T12:00:00Z")
                );

        when(
                userProfileService.updateMyLocation(
                        eq(authUserId),
                        any(UserLocationUpdateRequest.class)
                )
        ).thenReturn(response);

        mockMvc.perform(
                        put("/api/v1/users/me/location")
                                .with(authenticatedAs(authUserId))
                                .contentType("application/json")
                                .content(request)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.area").value("Ikeja"))
                .andExpect(jsonPath("$.latitude").doesNotExist())
                .andExpect(jsonPath("$.longitude").doesNotExist());

        verify(userProfileService).updateMyLocation(
                eq(authUserId),
                any(UserLocationUpdateRequest.class)
        );
    }


}