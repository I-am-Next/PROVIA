package com.pm.servicecatalog.domain.model;

import jakarta.persistence.*;

import java.util.Locale;
import java.util.UUID;

@Entity
@Table(
        name = "catalog_skills",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_catalog_skills_category_name",
                        columnNames = {"category_id", "normalized_name"}
                )
        },
        indexes = {
                @Index(name = "idx_catalog_skills_category", columnList = "category_id"),
                @Index(name = "idx_catalog_skills_active", columnList = "active")
        }
)
public class CatalogSkill extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "category_id", nullable = false)
    private UUID categoryId;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(name = "normalized_name", nullable = false, length = 150)
    private String normalizedName;

    @Column(length = 1000)
    private String description;

    @Column(nullable = false)
    private boolean active = true;

    protected CatalogSkill() {
    }

    private CatalogSkill(
            UUID categoryId,
            String name,
            String description
    ) {
        this.categoryId = requireId(categoryId, "Category ID");
        setName(name);
        this.description = normalizeDescription(description);
        this.active = true;
    }

    public static CatalogSkill create(
            UUID categoryId,
            String name,
            String description
    ) {
        return new CatalogSkill(categoryId, name, description);
    }

    public void update(
            UUID categoryId,
            String name,
            String description
    ) {
        this.categoryId = requireId(categoryId, "Category ID");
        setName(name);
        this.description = normalizeDescription(description);
    }

    public void deactivate() {
        this.active = false;
    }

    public void activate() {
        this.active = true;
    }

    private void setName(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Skill name is required");
        }

        this.name = value.trim();
        this.normalizedName = this.name.toLowerCase(Locale.ROOT);
    }

    private static String normalizeDescription(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static UUID requireId(UUID value, String field) {
        if (value == null) {
            throw new IllegalArgumentException(field + " is required");
        }
        return value;
    }

    public UUID getId() {
        return id;
    }

    public UUID getCategoryId() {
        return categoryId;
    }

    public String getName() {
        return name;
    }

    public String getNormalizedName() {
        return normalizedName;
    }

    public String getDescription() {
        return description;
    }

    public boolean isActive() {
        return active;
    }
}