package com.pm.userservice.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UserProfileTest {

    @Test
    void constructor_setsRequiredFields() {

        UserProfile profile =
                new UserProfile(
                        "auth-user-123",
                        "user@example.com"
                );

        assertEquals(
                "auth-user-123",
                profile.getAuthUserId()
        );

        assertEquals(
                "user@example.com",
                profile.getEmail()
        );

        assertNotNull(profile.getCreatedAt());
    }

    @Test
    void updateProfile_updatesProvidedFields() {

        UserProfile profile =
                new UserProfile(
                        "auth-user-123",
                        "user@example.com"
                );

        profile.updateProfile(
                "Emmanuel",
                "Nde",
                "08012345678"
        );

        assertEquals(
                "Emmanuel",
                profile.getFirstName()
        );

        assertEquals(
                "Nde",
                profile.getLastName()
        );

        assertEquals(
                "08012345678",
                profile.getPhone()
        );
    }

    @Test
    void updateProfile_doesNotOverwriteFieldsWithNull() {

        UserProfile profile =
                new UserProfile(
                        "auth-user-123",
                        "user@example.com"
                );

        profile.updateProfile(
                "Emmanuel",
                "Nde",
                "08012345678"
        );

        profile.updateProfile(
                null,
                null,
                null
        );

        assertEquals(
                "Emmanuel",
                profile.getFirstName()
        );

        assertEquals(
                "Nde",
                profile.getLastName()
        );

        assertEquals(
                "08012345678",
                profile.getPhone()
        );
    }


    @Test
    void updatePreferredLocation_updatesAllLocationFields() {

        UserProfile profile =
                new UserProfile(
                        "auth-user-123",
                        "user@example.com"
                );

        profile.updatePreferredLocation(
                "Nigeria",
                "FCT",
                "Abuja",
                "Gwarinpa",
                9.0765,
                7.3986
        );

        assertEquals("Nigeria", profile.getCountry());
        assertEquals("FCT", profile.getState());
        assertEquals("Abuja", profile.getCity());
        assertEquals("Gwarinpa", profile.getArea());
        assertEquals(9.0765, profile.getLatitude());
        assertEquals(7.3986, profile.getLongitude());
        assertNotNull(profile.getLocationUpdatedAt());
    }

    @Test
    void updatePreferredLocation_replacesPreviousLocation() {

        UserProfile profile =
                new UserProfile(
                        "auth-user-123",
                        "user@example.com"
                );

        profile.updatePreferredLocation(
                "Nigeria",
                "FCT",
                "Abuja",
                "Gwarinpa",
                9.0765,
                7.3986
        );

        profile.updatePreferredLocation(
                "Nigeria",
                "Lagos",
                "Lagos",
                "Ikeja",
                null,
                null
        );

        assertEquals("Nigeria", profile.getCountry());
        assertEquals("Lagos", profile.getState());
        assertEquals("Lagos", profile.getCity());
        assertEquals("Ikeja", profile.getArea());
        assertNull(profile.getLatitude());
        assertNull(profile.getLongitude());
        assertNotNull(profile.getLocationUpdatedAt());
    }

    @Test
    void updatePreferredLocation_doesNotChangeProfileIdentityOrPersonalDetails() {

        UserProfile profile =
                new UserProfile(
                        "auth-user-123",
                        "user@example.com"
                );

        profile.updateProfile(
                "Emmanuel",
                "Nde",
                "08012345678"
        );

        profile.updatePreferredLocation(
                "Nigeria",
                "FCT",
                "Abuja",
                "Gwarinpa",
                9.0765,
                7.3986
        );

        assertEquals("auth-user-123", profile.getAuthUserId());
        assertEquals("user@example.com", profile.getEmail());
        assertEquals("Emmanuel", profile.getFirstName());
        assertEquals("Nde", profile.getLastName());
        assertEquals("08012345678", profile.getPhone());
    }


}