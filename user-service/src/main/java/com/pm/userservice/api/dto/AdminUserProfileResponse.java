package com.pm.userservice.api.dto;

import com.pm.userservice.domain.UserProfile;

import java.time.Instant;
import java.util.UUID;

public record AdminUserProfileResponse(
        UUID userId,
        String email,
        String firstName,
        String lastName,
        String phone,
        String country,
        String state,
        String city,
        String area,
        Instant memberSince
) {

    public static AdminUserProfileResponse from(UserProfile profile) {
        return new AdminUserProfileResponse(
                UUID.fromString(profile.getAuthUserId()),
                profile.getEmail(),
                profile.getFirstName(),
                profile.getLastName(),
                profile.getPhone(),
                profile.getCountry(),
                profile.getState(),
                profile.getCity(),
                profile.getArea(),
                profile.getCreatedAt()
        );
    }
}