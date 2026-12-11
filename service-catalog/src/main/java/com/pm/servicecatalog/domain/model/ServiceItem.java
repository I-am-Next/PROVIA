package com.pm.servicecatalog.domain.model;

import jakarta.persistence.*;

import java.util.UUID;

@Entity
@Table(name = "service_items")
public class ServiceItem extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String name;

    private String description;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "category_id", nullable = false)
    private UUID categoryId;

    protected ServiceItem() {
    }

    private ServiceItem(
            String name,
            String description,
            UUID categoryId
    ) {
        setName(name);
        setDescription(description);
        this.categoryId = requireCategoryId(categoryId);
        this.active = true;
    }

    public static ServiceItem create(
            String name,
            String description,
            UUID categoryId
    ) {
        return new ServiceItem(name, description, categoryId);
    }

    public void update(
            String name,
            String description,
            UUID categoryId
    ) {
        setName(name);
        setDescription(description);
        this.categoryId = requireCategoryId(categoryId);
    }

    public void deactivate() {
        this.active = false;
    }

    public void activate() {
        this.active = true;
    }

    private void setName(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "Service name cannot be empty"
            );
        }
        this.name = value.trim();
    }

    private void setDescription(String value) {
        this.description = value == null || value.isBlank()
                ? null
                : value.trim();
    }

    private static UUID requireCategoryId(UUID value) {
        if (value == null) {
            throw new IllegalArgumentException(
                    "Category ID is required"
            );
        }
        return value;
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public UUID getCategoryId() {
        return categoryId;
    }

    public boolean isActive() {
        return active;
    }
}