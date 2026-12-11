package com.pm.searchservice.infrastructure.elasticsearch;

import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Document(indexName = "providers")
public class ProviderSearchDocumentEntity {

    @Id
    private UUID providerId;

    @Field(type = FieldType.Text)
    private String providerName;

    @Field(type = FieldType.Text)
    private String description;

    @Field(type = FieldType.Integer)
    private Integer yearsOfExperience;

    @Field(type = FieldType.Text)
    private String location;

    @Field(type = FieldType.Text)
    private String addressLine1;

    @Field(type = FieldType.Text)
    private String addressLine2;

    @MultiField(
            mainField = @Field(type = FieldType.Text),
            otherFields = @InnerField(suffix = "keyword", type = FieldType.Keyword)
    )
    private String city;

    @MultiField(
            mainField = @Field(type = FieldType.Text),
            otherFields = @InnerField(suffix = "keyword", type = FieldType.Keyword)
    )
    private String state;

    @MultiField(
            mainField = @Field(type = FieldType.Text),
            otherFields = @InnerField(suffix = "keyword", type = FieldType.Keyword)
    )
    private String country;

    @MultiField(
            mainField = @Field(type = FieldType.Text),
            otherFields = @InnerField(suffix = "keyword", type = FieldType.Keyword)
    )
    private String countryCode;

    @Field(type = FieldType.Keyword)
    private String postalCode;

    @Field(type = FieldType.Text)
    private String landmark;

    @Field(type = FieldType.Double)
    private BigDecimal latitude;

    @Field(type = FieldType.Double)
    private BigDecimal longitude;

    @Field(type = FieldType.Double)
    private BigDecimal rating;

    @Field(type = FieldType.Integer)
    private int reviewCount;

    @Field(type = FieldType.Boolean)
    private boolean verified;

    @Field(type = FieldType.Keyword)
    private UUID profilePhotoMediaId;

    @Field(type = FieldType.Boolean)
    private boolean accountActive = true;

    @Field(type = FieldType.Long)
    private long accountStatusVersion;

    @Field(type = FieldType.Nested)
    private List<ServiceSearchItem> services;

    protected ProviderSearchDocumentEntity() {
    }

    public ProviderSearchDocumentEntity(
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

    public ProviderSearchDocumentEntity(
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

    public ProviderSearchDocumentEntity(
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
    public boolean isAccountActive() { return accountActive; }
    public long getAccountStatusVersion() { return accountStatusVersion; }
    public List<ServiceSearchItem> getServices() { return services; }

    public static class ServiceSearchItem {

        @Field(type = FieldType.Keyword)
        private UUID providerServiceId;

        @Field(type = FieldType.Keyword)
        private UUID serviceItemId;

        @Field(type = FieldType.Text)
        private String serviceName;

        @Field(type = FieldType.Keyword)
        private UUID categoryId;

        @Field(type = FieldType.Text)
        private String categoryName;

        @Field(type = FieldType.Double)
        private BigDecimal price;

        @Field(type = FieldType.Boolean)
        private boolean active;

        @Field(type = FieldType.Keyword)
        private String serviceMode;

        protected ServiceSearchItem() {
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

        public ServiceSearchItem(
                UUID providerServiceId,
                UUID serviceItemId,
                String serviceName,
                UUID categoryId,
                String categoryName,
                BigDecimal price,
                boolean active,
                String serviceMode
        ) {
            this.providerServiceId = providerServiceId;
            this.serviceItemId = serviceItemId;
            this.serviceName = serviceName;
            this.categoryId = categoryId;
            this.categoryName = categoryName;
            this.price = price;
            this.active = active;
            this.serviceMode =
                    serviceMode == null || serviceMode.isBlank()
                            ? "ONSITE"
                            : serviceMode;
        }

        public UUID getProviderServiceId() { return providerServiceId; }
        public UUID getServiceItemId() { return serviceItemId; }
        public String getServiceName() { return serviceName; }
        public UUID getCategoryId() { return categoryId; }
        public String getCategoryName() { return categoryName; }
        public BigDecimal getPrice() { return price; }
        public boolean isActive() { return active; }
        public String getServiceMode() { return serviceMode; }
    }
}