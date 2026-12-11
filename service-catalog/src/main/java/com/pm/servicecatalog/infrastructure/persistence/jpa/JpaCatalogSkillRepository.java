package com.pm.servicecatalog.infrastructure.persistence.jpa;

import com.pm.servicecatalog.domain.model.CatalogSkill;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface JpaCatalogSkillRepository
        extends JpaRepository<CatalogSkill, UUID> {

    Optional<CatalogSkill> findByIdAndActiveTrue(UUID id);

    Optional<CatalogSkill> findByCategoryIdAndNormalizedName(
            UUID categoryId,
            String normalizedName
    );

    List<CatalogSkill> findByCategoryIdAndActiveTrue(UUID categoryId);

    List<CatalogSkill> findAllByIdInAndActiveTrue(List<UUID> ids);
}