package com.pm.userservice.application.service.impl;

import com.pm.userservice.api.dto.UserLocationUpdateRequest;
import com.pm.userservice.api.dto.UserProfileResponse;
import com.pm.userservice.domain.UserProfile;
import com.pm.userservice.exception.UserProfileNotFoundException;
import com.pm.userservice.infrastructure.persistence.UserProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserProfileServiceImplTest {

    @Mock
    private UserProfileRepository repository;

    @InjectMocks
    private UserProfileServiceImpl service;

    private UserProfile profile;

    @BeforeEach
    void setUp() {
        profile = new UserProfile(
                "auth-user-123",
                "user@example.com"
        );
    }

    @Test
    void updateMyLocation_updatesAuthenticatedUsersLocation() {

        when(repository.findByAuthUserId("auth-user-123"))
                .thenReturn(Optional.of(profile));

        UserLocationUpdateRequest request =
                new UserLocationUpdateRequest(
                        "Nigeria",
                        "FCT",
                        "Abuja",
                        "Gwarinpa",
                        9.0765,
                        7.3986
                );

        UserProfileResponse response =
                service.updateMyLocation(
                        "auth-user-123",
                        request
                );

        assertEquals("auth-user-123", response.authUserId());
        assertEquals("Nigeria", response.country());
        assertEquals("FCT", response.state());
        assertEquals("Abuja", response.city());
        assertEquals("Gwarinpa", response.area());
        assertEquals(9.0765, response.latitude());
        assertEquals(7.3986, response.longitude());
        assertNotNull(response.locationUpdatedAt());

        verify(repository).findByAuthUserId("auth-user-123");
    }

    @Test
    void updateMyLocation_throwsWhenAuthenticatedUserDoesNotExist() {

        when(repository.findByAuthUserId("unknown-user"))
                .thenReturn(Optional.empty());

        UserLocationUpdateRequest request =
                new UserLocationUpdateRequest(
                        "Nigeria",
                        "FCT",
                        "Abuja",
                        "Gwarinpa",
                        9.0765,
                        7.3986
                );

        assertThrows(
                UserProfileNotFoundException.class,
                () -> service.updateMyLocation(
                        "unknown-user",
                        request
                )
        );

        verify(repository).findByAuthUserId("unknown-user");
    }

    @Test
    void updateMyLocation_supportsManualLocationWithoutCoordinates() {

        when(repository.findByAuthUserId("auth-user-123"))
                .thenReturn(Optional.of(profile));

        UserLocationUpdateRequest request =
                new UserLocationUpdateRequest(
                        "Nigeria",
                        "Lagos",
                        "Lagos",
                        "Ikeja",
                        null,
                        null
                );

        UserProfileResponse response =
                service.updateMyLocation(
                        "auth-user-123",
                        request
                );

        assertEquals("Ikeja", response.area());
        assertNull(response.latitude());
        assertNull(response.longitude());
        assertNotNull(response.locationUpdatedAt());
    }
}
