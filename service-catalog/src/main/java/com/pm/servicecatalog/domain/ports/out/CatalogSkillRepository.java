package com.pm.servicecatalog.domain.ports.out;

import com.pm.servicecatalog.domain.model.CatalogSkill;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CatalogSkillRepository {

    CatalogSkill save(CatalogSkill skill);

    Optional<CatalogSkill> findById(UUID id);

    Optional<CatalogSkill> findByIdAndActiveTrue(UUID id);

    Optional<CatalogSkill> findByCategoryIdAndNormalizedName(
            UUID categoryId,
            String normalizedName
    );

    List<CatalogSkill> findAll();

    List<CatalogSkill> findByCategoryIdAndActiveTrue(UUID categoryId);

    List<CatalogSkill> findAllActiveByIds(List<UUID> ids);
}