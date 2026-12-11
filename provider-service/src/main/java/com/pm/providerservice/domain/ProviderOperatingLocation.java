package com.pm.providerservice.domain;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "provider_operating_locations",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_provider_operating_locations_profile",
                        columnNames = "provider_profile_id"
                )
        }
)
public class ProviderOperatingLocation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "provider_profile_id",
            nullable = false,
            unique = true,
            foreignKey = @ForeignKey(
                    name = "fk_operating_location_provider_profile"
            )
    )
    private ProviderProfile providerProfile;

    @Column(name = "address_line1", nullable = false, length = 255)
    private String addressLine1;

    @Column(name = "address_line2", length = 255)
    private String addressLine2;

    @Column(nullable = false, length = 100)
    private String city;

    @Column(nullable = false, length = 100)
    private String state;

    @Column(nullable = false, length = 100)
    private String country;

    @Column(name = "country_code", nullable = false, length = 2)
    private String countryCode;

    @Column(name = "postal_code", length = 30)
    private String postalCode;

    @Column(length = 255)
    private String landmark;

    @Column(precision = 10, scale = 7)
    private BigDecimal latitude;

    @Column(precision = 10, scale = 7)
    private BigDecimal longitude;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ProviderOperatingLocation() {
        // Required by JPA
    }

    public ProviderOperatingLocation(
            ProviderProfile providerProfile,
            String addressLine1,
            String addressLine2,
            String city,
            String state,
            String country,
            String countryCode,
            String postalCode,
            String landmark,
            BigDecimal latitude,
            BigDecimal longitude
    ) {
        this.providerProfile = providerProfile;
        updateLocation(
                addressLine1,
                addressLine2,
                city,
                state,
                country,
                countryCode,
                postalCode,
                landmark,
                latitude,
                longitude
        );

        this.createdAt = Instant.now();
    }

    public void updateLocation(
            String addressLine1,
            String addressLine2,
            String city,
            String state,
            String country,
            String countryCode,
            String postalCode,
            String landmark,
            BigDecimal latitude,
            BigDecimal longitude
    ) {
        this.addressLine1 = addressLine1;
        this.addressLine2 = addressLine2;
        this.city = city;
        this.state = state;
        this.country = country;
        this.countryCode = countryCode;
        this.postalCode = postalCode;
        this.landmark = landmark;
        this.latitude = latitude;
        this.longitude = longitude;
        this.updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public ProviderProfile getProviderProfile() {
        return providerProfile;
    }

    public String getAddressLine1() {
        return addressLine1;
    }

    public String getAddressLine2() {
        return addressLine2;
    }

    public String getCity() {
        return city;
    }

    public String getState() {
        return state;
    }

    public String getCountry() {
        return country;
    }

    public String getCountryCode() {
        return countryCode;
    }

    public String getPostalCode() {
        return postalCode;
    }

    public String getLandmark() {
        return landmark;
    }

    public BigDecimal getLatitude() {
        return latitude;
    }

    public BigDecimal getLongitude() {
        return longitude;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}