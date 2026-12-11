package com.pm.providerservice.domain;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "provider_profiles",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_provider_profiles_auth_user_id",
                        columnNames = "auth_user_id"
                )
        }
)
public class ProviderProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "auth_user_id", nullable = false)
    private String authUserId;

    @Enumerated(EnumType.STRING)
    @Column(name = "provider_type", nullable = false, length = 20)
    private ProviderType providerType;

    @Column(name = "first_name", length = 100)
    private String firstName;

    @Column(name = "last_name", length = 100)
    private String lastName;

    @Column(name = "display_name", nullable = false, length = 255)
    private String displayName;

    @Column(name = "business_name", length = 255)
    private String businessName;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String category;

    @Column(length = 2000)
    private String description;

    @Column(name = "years_of_experience")
    private Integer yearsOfExperience;

    private String phone;

    @Column(name = "business_logo_media_id")
    private UUID businessLogoMediaId;

    @Column(name = "profile_photo_media_id")
    private UUID profilePhotoMediaId;

    @Column(nullable = false)
    private boolean verified = false;

    @Column(name = "account_active", nullable = false)
    private boolean accountActive = true;

    @Column(nullable = false)
    private double averageRating = 0.0;

    @Column(nullable = false)
    private int ratingCount = 0;

    @Column(name = "accepting_bookings", nullable = false)
    private boolean acceptingBookings = true;

    @Column(name = "availability_updated_at")
    private Instant availabilityUpdatedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Version
    @Column(nullable = false)
    private Long version;

    protected ProviderProfile() {
        // JPA
    }

    public ProviderProfile(
            String authUserId,
            String businessName,
            String category,
            String email
    ) {
        this.authUserId = authUserId;
        this.providerType = ProviderType.BUSINESS;
        this.businessName = businessName;
        this.displayName = businessName;
        this.category = category;
        this.email = email;
        this.createdAt = Instant.now();
    }

    public ProviderProfile(
            String authUserId,
            ProviderType providerType,
            String firstName,
            String lastName,
            String displayName,
            String businessName,
            String category,
            String email
    ) {
        this.authUserId = authUserId;
        this.providerType = providerType;
        this.firstName = firstName;
        this.lastName = lastName;
        this.displayName = displayName;
        this.businessName = businessName;
        this.category = category;
        this.email = email;
        this.createdAt = Instant.now();
    }

    public void updateIdentity(
            ProviderType providerType,
            String firstName,
            String lastName,
            String displayName,
            String businessName
    ) {
        this.providerType = providerType;
        this.firstName = firstName;
        this.lastName = lastName;
        this.displayName = displayName;
        this.businessName = businessName;
    }

    public void updateBusinessName(String businessName) {
        this.businessName = businessName;

        if (this.providerType == ProviderType.BUSINESS) {
            this.displayName = businessName;
        }
    }

    public void updateCategory(String category) {
        this.category = category;
    }

    public void updateDescription(String description) {
        this.description = description;
    }

    public void updateYearsOfExperience(Integer yearsOfExperience) {
        this.yearsOfExperience = yearsOfExperience;
    }

    public void updateProfessionalDetails(
            String description,
            Integer yearsOfExperience
    ) {
        this.description = description;
        this.yearsOfExperience = yearsOfExperience;
    }

    public void updatePhone(String phone) {
        this.phone = phone;
    }

    public void updateProfilePhoto(UUID mediaId) {
        this.profilePhotoMediaId = mediaId;
    }

    public void updateBusinessLogo(UUID mediaId) {
        this.businessLogoMediaId = mediaId;
    }

    public void updateAvailability(boolean acceptingBookings) {
        this.acceptingBookings = acceptingBookings;
        this.availabilityUpdatedAt = Instant.now();
    }

    public void verify() {
        this.verified = true;
    }

    public void revokeVerification() {
        this.verified = false;
    }

    public void deactivateAccount() {
        this.accountActive = false;
        this.acceptingBookings = false;
    }

    public void reactivateAccount() {
        this.accountActive = true;
    }

    public boolean isAccountActive() {
        return accountActive;
    }

    public UUID getId() {
        return id;
    }

    public String getAuthUserId() {
        return authUserId;
    }

    public ProviderType getProviderType() {
        return providerType;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getBusinessName() {
        return businessName;
    }

    public String getEmail() {
        return email;
    }

    public String getCategory() {
        return category;
    }

    public String getDescription() {
        return description;
    }

    public Integer getYearsOfExperience() {
        return yearsOfExperience;
    }

    public String getPhone() {
        return phone;
    }

    public UUID getBusinessLogoMediaId() {
        return businessLogoMediaId;
    }

    public UUID getProfilePhotoMediaId() {
        return profilePhotoMediaId;
    }

    public boolean isVerified() {
        return verified;
    }

    public double getAverageRating() {
        return averageRating;
    }

    public int getRatingCount() {
        return ratingCount;
    }

    public boolean isAcceptingBookings() {
        return acceptingBookings;
    }

    public Instant getAvailabilityUpdatedAt() {
        return availabilityUpdatedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Long getVersion() {
        return version;
    }
}