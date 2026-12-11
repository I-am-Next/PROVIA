package com.pm.servicecatalog.infrastructure.persistence.adapter;

import com.pm.servicecatalog.domain.model.CatalogSkill;
import com.pm.servicecatalog.domain.ports.out.CatalogSkillRepository;
import com.pm.servicecatalog.infrastructure.persistence.jpa.JpaCatalogSkillRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
public class CatalogSkillRepositoryAdapter
        implements CatalogSkillRepository {

    private final JpaCatalogSkillRepository repository;

    public CatalogSkillRepositoryAdapter(
            JpaCatalogSkillRepository repository
    ) {
        this.repository = repository;
    }

    @Override
    public CatalogSkill save(CatalogSkill skill) {
        return repository.save(skill);
    }

    @Override
    public Optional<CatalogSkill> findById(UUID id) {
        return repository.findById(id);
    }

    @Override
    public Optional<CatalogSkill> findByIdAndActiveTrue(UUID id) {
        return repository.findByIdAndActiveTrue(id);
    }

    @Override
    public Optional<CatalogSkill> findByCategoryIdAndNormalizedName(
            UUID categoryId,
            String normalizedName
    ) {
        return repository.findByCategoryIdAndNormalizedName(
                categoryId,
                normalizedName
        );
    }

    @Override
    public List<CatalogSkill> findAll() {
        return repository.findAll();
    }

    @Override
    public List<CatalogSkill> findByCategoryIdAndActiveTrue(
            UUID categoryId
    ) {
        return repository.findByCategoryIdAndActiveTrue(categoryId);
    }

    @Override
    public List<CatalogSkill> findAllActiveByIds(List<UUID> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }

        return repository.findAllByIdInAndActiveTrue(ids);
    }
}