package com.pm.servicecatalog.infrastructure.persistence.jpa;

import com.pm.servicecatalog.domain.model.ServiceSkillRequirement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface JpaServiceSkillRequirementRepository
        extends JpaRepository<ServiceSkillRequirement, UUID> {

    List<ServiceSkillRequirement>
    findByServiceItemIdAndActiveTrue(UUID serviceItemId);

    List<ServiceSkillRequirement>
    findByServiceItemIdInAndActiveTrue(List<UUID> serviceItemIds);

    void deleteByServiceItemId(UUID serviceItemId);
}