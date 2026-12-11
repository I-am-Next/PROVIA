package com.pm.userservice.api.dto;

import com.pm.userservice.domain.UserProfile;

import java.time.Instant;
import java.util.UUID;

public record CustomerSummaryResponse(
        UUID userId,
        String displayName,
        String city,
        String state,
        String country,
        Instant memberSince
) {

    public static CustomerSummaryResponse from(UserProfile profile) {

        String firstName = profile.getFirstName();
        String lastName = profile.getLastName();

        String displayName = (
                firstName == null ? "" : firstName.trim()
        ) + " " + (
                lastName == null ? "" : lastName.trim()
        );

        displayName = displayName.trim();

        if (displayName.isBlank()) {
            displayName = "Customer";
        }

        return new CustomerSummaryResponse(
                UUID.fromString(profile.getAuthUserId()),
                displayName,
                profile.getCity(),
                profile.getState(),
                profile.getCountry(),
                profile.getCreatedAt()
        );
    }
}