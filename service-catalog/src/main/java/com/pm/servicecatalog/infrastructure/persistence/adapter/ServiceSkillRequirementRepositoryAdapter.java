package com.pm.servicecatalog.infrastructure.persistence.adapter;

import com.pm.servicecatalog.domain.model.ServiceSkillRequirement;
import com.pm.servicecatalog.domain.ports.out.ServiceSkillRequirementRepository;
import com.pm.servicecatalog.infrastructure.persistence.jpa.JpaServiceSkillRequirementRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
public class ServiceSkillRequirementRepositoryAdapter
        implements ServiceSkillRequirementRepository {

    private final JpaServiceSkillRequirementRepository repository;

    public ServiceSkillRequirementRepositoryAdapter(
            JpaServiceSkillRequirementRepository repository
    ) {
        this.repository = repository;
    }

    @Override
    public ServiceSkillRequirement save(
            ServiceSkillRequirement requirement
    ) {
        return repository.save(requirement);
    }

    @Override
    public List<ServiceSkillRequirement> saveAll(
            List<ServiceSkillRequirement> requirements
    ) {
        return repository.saveAll(requirements);
    }

    @Override
    public List<ServiceSkillRequirement> findActiveByServiceItemId(
            UUID serviceItemId
    ) {
        return repository.findByServiceItemIdAndActiveTrue(serviceItemId);
    }

    @Override
    public List<ServiceSkillRequirement> findActiveByServiceItemIds(
            List<UUID> serviceItemIds
    ) {
        if (serviceItemIds == null || serviceItemIds.isEmpty()) {
            return List.of();
        }
        return repository.findByServiceItemIdInAndActiveTrue(serviceItemIds);
    }

    @Override
    public void deleteByServiceItemId(UUID serviceItemId) {
        repository.deleteByServiceItemId(serviceItemId);
    }
}