package com.pm.servicecatalog.domain.ports.out;

import com.pm.servicecatalog.domain.model.ServiceSkillRequirement;

import java.util.List;
import java.util.UUID;

public interface ServiceSkillRequirementRepository {

    ServiceSkillRequirement save(ServiceSkillRequirement requirement);

    List<ServiceSkillRequirement> saveAll(
            List<ServiceSkillRequirement> requirements
    );

    List<ServiceSkillRequirement> findActiveByServiceItemId(
            UUID serviceItemId
    );

    List<ServiceSkillRequirement> findActiveByServiceItemIds(
            List<UUID> serviceItemIds
    );

    void deleteByServiceItemId(UUID serviceItemId);
}