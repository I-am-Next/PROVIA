package com.pm.servicecatalog.domain.model;

import jakarta.persistence.*;

import java.util.UUID;

@Entity
@Table(
        name = "service_skill_requirements",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_service_skill_requirement",
                        columnNames = {"service_item_id", "skill_id"}
                )
        },
        indexes = {
                @Index(
                        name = "idx_service_skill_requirements_service",
                        columnList = "service_item_id"
                ),
                @Index(
                        name = "idx_service_skill_requirements_skill",
                        columnList = "skill_id"
                )
        }
)
public class ServiceSkillRequirement extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "service_item_id", nullable = false)
    private UUID serviceItemId;

    @Column(name = "skill_id", nullable = false)
    private UUID skillId;

    @Column(nullable = false)
    private boolean active = true;

    protected ServiceSkillRequirement() {
    }

    private ServiceSkillRequirement(UUID serviceItemId, UUID skillId) {
        this.serviceItemId = requireId(serviceItemId, "Service item ID");
        this.skillId = requireId(skillId, "Skill ID");
        this.active = true;
    }

    public static ServiceSkillRequirement create(
            UUID serviceItemId,
            UUID skillId
    ) {
        return new ServiceSkillRequirement(serviceItemId, skillId);
    }

    public void deactivate() {
        this.active = false;
    }

    public void activate() {
        this.active = true;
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

    public UUID getServiceItemId() {
        return serviceItemId;
    }

    public UUID getSkillId() {
        return skillId;
    }

    public boolean isActive() {
        return active;
    }
}