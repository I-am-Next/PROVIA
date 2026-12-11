package com.pm.userservice.domain;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "user_profiles")
public class UserProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, updatable = false)
    private String authUserId;

    @Column(nullable = false)
    private String email;

    private String firstName;

    private String lastName;

    private String phone;

    private String country;

    private String state;

    private String city;

    private String area;

    private Double latitude;

    private Double longitude;

    private Instant locationUpdatedAt;

    @Column(nullable = false)
    private Instant createdAt;

    protected UserProfile() {
    }

    public UserProfile(
            String authUserId,
            String email
    ) {
        this.authUserId = authUserId;
        this.email = email;
        this.createdAt = Instant.now();
    }

    public void updateProfile(
            String firstName,
            String lastName,
            String phone
    ) {

        if (firstName != null) {
            this.firstName = firstName;
        }

        if (lastName != null) {
            this.lastName = lastName;
        }

        if (phone != null) {
            this.phone = phone;
        }
    }

    public void updatePreferredLocation(
            String country,
            String state,
            String city,
            String area,
            Double latitude,
            Double longitude
    ) {
        this.country = country;
        this.state = state;
        this.city = city;
        this.area = area;
        this.latitude = latitude;
        this.longitude = longitude;
        this.locationUpdatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getAuthUserId() {
        return authUserId;
    }

    public String getEmail() {
        return email;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getPhone() {
        return phone;
    }

    public String getCountry() {
        return country;
    }

    public String getState() {
        return state;
    }

    public String getCity() {
        return city;
    }

    public String getArea() {
        return area;
    }

    public Double getLatitude() {
        return latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    public Instant getLocationUpdatedAt() {
        return locationUpdatedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
