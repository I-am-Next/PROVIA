package com.pm.searchservice.domain.model;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class ProviderSearchDocument {

    private final UUID providerId;
    private final String providerName;
    private final String description;
    private final Integer yearsOfExperience;
    private final String location;

    private final String addressLine1;
    private final String addressLine2;
    private final String city;
    private final String state;
    private final String country;
    private final String countryCode;
    private final String postalCode;
    private final String landmark;
    private final BigDecimal latitude;
    private final BigDecimal longitude;

    private final BigDecimal rating;
    private final int reviewCount;
    private final boolean verified;
    private final UUID profilePhotoMediaId;
    private final List<ServiceSearchItem> services;

    private final boolean accountActive;
    private final long accountStatusVersion;

    public ProviderSearchDocument(
            UUID providerId,
            String providerName,
            String description,
            Integer yearsOfExperience,
            String location,
            String addressLine1,
            String addressLine2,
            String city,
            String state,
            String country,
            String countryCode,
            String postalCode,
            String landmark,
            BigDecimal latitude,
            BigDecimal longitude,
            BigDecimal rating,
            int reviewCount,
            boolean verified,
            UUID profilePhotoMediaId,
            List<ServiceSearchItem> services,
            boolean accountActive,
            long accountStatusVersion
    ) {
        this.providerId = providerId;
        this.providerName = providerName;
        this.description = description;
        this.yearsOfExperience = yearsOfExperience;
        this.location = location;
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
        this.rating = rating;
        this.reviewCount = reviewCount;
        this.verified = verified;
        this.profilePhotoMediaId = profilePhotoMediaId;
        this.services = services == null ? List.of() : List.copyOf(services);
        this.accountActive = accountActive;
        this.accountStatusVersion = Math.max(0, accountStatusVersion);
    }

    public ProviderSearchDocument(
            UUID providerId,
            String providerName,
            String description,
            Integer yearsOfExperience,
            String location,
            String addressLine1,
            String addressLine2,
            String city,
            String state,
            String country,
            String countryCode,
            String postalCode,
            String landmark,
            BigDecimal latitude,
            BigDecimal longitude,
            BigDecimal rating,
            int reviewCount,
            boolean verified,
            UUID profilePhotoMediaId,
            List<ServiceSearchItem> services
    ) {
        this(
                providerId, providerName, description, yearsOfExperience,
                location, addressLine1, addressLine2, city, state, country,
                countryCode, postalCode, landmark, latitude, longitude,
                rating, reviewCount, verified, profilePhotoMediaId, services,
                true, 0
        );
    }

    public ProviderSearchDocument(
            UUID providerId,
            String providerName,
            String description,
            Integer yearsOfExperience,
            String location,
            BigDecimal rating,
            int reviewCount,
            boolean verified,
            UUID profilePhotoMediaId,
            List<ServiceSearchItem> services
    ) {
        this(
                providerId, providerName, description, yearsOfExperience,
                location, null, null, null, null, null, null,
                null, null, null, null, rating, reviewCount, verified,
                profilePhotoMediaId, services, true, 0
        );
    }

    public ProviderSearchDocument(
            UUID providerId,
            String providerName,
            String description,
            String location,
            BigDecimal rating,
            int reviewCount,
            boolean verified,
            UUID profilePhotoMediaId,
            List<ServiceSearchItem> services
    ) {
        this(
                providerId, providerName, description, null, location,
                rating, reviewCount, verified, profilePhotoMediaId, services
        );
    }

    public UUID getProviderId() { return providerId; }
    public String getProviderName() { return providerName; }
    public String getDescription() { return description; }
    public Integer getYearsOfExperience() { return yearsOfExperience; }
    public String getLocation() { return location; }
    public String getAddressLine1() { return addressLine1; }
    public String getAddressLine2() { return addressLine2; }
    public String getCity() { return city; }
    public String getState() { return state; }
    public String getCountry() { return country; }
    public String getCountryCode() { return countryCode; }
    public String getPostalCode() { return postalCode; }
    public String getLandmark() { return landmark; }
    public BigDecimal getLatitude() { return latitude; }
    public BigDecimal getLongitude() { return longitude; }
    public BigDecimal getRating() { return rating; }
    public int getReviewCount() { return reviewCount; }
    public boolean isVerified() { return verified; }
    public UUID getProfilePhotoMediaId() { return profilePhotoMediaId; }
    public List<ServiceSearchItem> getServices() { return services; }
    public boolean isAccountActive() { return accountActive; }
    public long getAccountStatusVersion() { return accountStatusVersion; }

    public BigDecimal getStartingPrice() {
        return services.stream()
                .filter(ServiceSearchItem::active)
                .map(ServiceSearchItem::price)
                .filter(Objects::nonNull)
                .min(BigDecimal::compareTo)
                .orElse(null);
    }

    public record ServiceSearchItem(
            UUID providerServiceId,
            UUID serviceItemId,
            String serviceName,
            UUID categoryId,
            String categoryName,
            BigDecimal price,
            boolean active,
            String serviceMode
    ) {
        public ServiceSearchItem {
            if (serviceMode == null || serviceMode.isBlank()) {
                serviceMode = "ONSITE";
            }
        }

        public ServiceSearchItem(
                UUID providerServiceId,
                UUID serviceItemId,
                String serviceName,
                UUID categoryId,
                String categoryName,
                BigDecimal price,
                boolean active
        ) {
            this(
                    providerServiceId, serviceItemId, serviceName,
                    categoryId, categoryName, price, active, "ONSITE"
            );
        }
    }
}