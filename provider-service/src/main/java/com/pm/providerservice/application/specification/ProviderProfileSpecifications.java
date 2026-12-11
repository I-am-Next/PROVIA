package com.pm.providerservice.application.specification;

import com.pm.providerservice.domain.ProviderProfile;
import com.pm.providerservice.domain.ProviderType;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

import jakarta.persistence.criteria.Predicate;

import java.util.ArrayList;
import java.util.List;

@Component
public class ProviderProfileSpecifications {

    public Specification<ProviderProfile> build(
            String search,
            Boolean accountActive,
            Boolean identityVerified,
            ProviderType providerType,
            String category
    ) {
        Specification<ProviderProfile> specification =
                (root, query, criteriaBuilder) ->
                        criteriaBuilder.conjunction();

        if (search != null && !search.isBlank()) {
            String pattern = "%" + search.trim().toLowerCase() + "%";

            specification = specification.and(
                    (root, query, criteriaBuilder) -> {
                        List<Predicate> predicates = new ArrayList<>();

                        predicates.add(
                                criteriaBuilder.like(
                                        criteriaBuilder.lower(
                                                root.get("displayName")
                                        ),
                                        pattern
                                )
                        );

                        predicates.add(
                                criteriaBuilder.like(
                                        criteriaBuilder.lower(
                                                root.get("businessName")
                                        ),
                                        pattern
                                )
                        );

                        predicates.add(
                                criteriaBuilder.like(
                                        criteriaBuilder.lower(
                                                root.get("firstName")
                                        ),
                                        pattern
                                )
                        );

                        predicates.add(
                                criteriaBuilder.like(
                                        criteriaBuilder.lower(
                                                root.get("lastName")
                                        ),
                                        pattern
                                )
                        );

                        predicates.add(
                                criteriaBuilder.like(
                                        criteriaBuilder.lower(
                                                root.get("email")
                                        ),
                                        pattern
                                )
                        );

                        predicates.add(
                                criteriaBuilder.like(
                                        criteriaBuilder.lower(
                                                root.get("phone")
                                        ),
                                        pattern
                                )
                        );

                        predicates.add(
                                criteriaBuilder.like(
                                        criteriaBuilder.lower(
                                                root.get("category")
                                        ),
                                        pattern
                                )
                        );

                        return criteriaBuilder.or(
                                predicates.toArray(new Predicate[0])
                        );
                    }
            );
        }

        if (accountActive != null) {
            specification = specification.and(
                    (root, query, criteriaBuilder) ->
                            criteriaBuilder.equal(
                                    root.get("accountActive"),
                                    accountActive
                            )
            );
        }

        if (identityVerified != null) {
            specification = specification.and(
                    (root, query, criteriaBuilder) ->
                            criteriaBuilder.equal(
                                    root.get("verified"),
                                    identityVerified
                            )
            );
        }

        if (providerType != null) {
            specification = specification.and(
                    (root, query, criteriaBuilder) ->
                            criteriaBuilder.equal(
                                    root.get("providerType"),
                                    providerType
                            )
            );
        }

        if (category != null && !category.isBlank()) {
            String normalizedCategory =
                    category.trim().toLowerCase();

            specification = specification.and(
                    (root, query, criteriaBuilder) ->
                            criteriaBuilder.equal(
                                    criteriaBuilder.lower(
                                            root.get("category")
                                    ),
                                    normalizedCategory
                            )
            );
        }

        return specification;
    }
}