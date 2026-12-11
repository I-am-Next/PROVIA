package com.pm.searchservice.infrastructure.elasticsearch;

import co.elastic.clients.elasticsearch._types.SortOptions;
import co.elastic.clients.elasticsearch._types.SortOrder;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.json.JsonData;
import com.pm.searchservice.domain.model.ProviderSearchCriteria;
import com.pm.searchservice.domain.model.ProviderSearchDocument;
import com.pm.searchservice.domain.model.SearchResult;
import com.pm.searchservice.domain.ports.out.ProviderSearchRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.client.elc.NativeQueryBuilder;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

@Component
public class ProviderSearchRepositoryImpl
        implements ProviderSearchRepository {

    private final ElasticsearchOperations elasticsearchOperations;

    public ProviderSearchRepositoryImpl(
            ElasticsearchOperations elasticsearchOperations
    ) {
        this.elasticsearchOperations = elasticsearchOperations;
    }

    @Override
    public void save(ProviderSearchDocument document) {
        elasticsearchOperations.save(toEntity(document));
    }

    @Override
    public Optional<ProviderSearchDocument> findByProviderId(UUID providerId) {
        ProviderSearchDocumentEntity entity =
                elasticsearchOperations.get(
                        providerId.toString(),
                        ProviderSearchDocumentEntity.class
                );

        return entity == null
                ? Optional.empty()
                : Optional.of(toDomain(entity));
    }

    @Override
    public List<ProviderSearchDocument> findByServiceItemId(
            UUID serviceItemId
    ) {
        NativeQuery searchQuery = NativeQuery.builder()
                .withQuery(q -> q.bool(bool -> bool
                        .filter(activeProviderFilter())
                        .filter(f -> f.nested(nested -> nested
                                .path("services")
                                .query(nestedQuery ->
                                        nestedQuery.term(t -> t
                                                .field("services.serviceItemId")
                                                .value(serviceItemId.toString())
                                        )
                                )
                        ))
                ))
                .build();

        SearchHits<ProviderSearchDocumentEntity> hits =
                elasticsearchOperations.search(
                        searchQuery,
                        ProviderSearchDocumentEntity.class
                );

        return hits.getSearchHits()
                .stream()
                .map(hit -> toDomain(hit.getContent()))
                .toList();
    }

    @Override
    public SearchResult<ProviderSearchDocument> search(
            ProviderSearchCriteria criteria
    ) {
        NativeQueryBuilder queryBuilder = NativeQuery.builder()
                .withQuery(q -> q.bool(bool -> {

                    // Suspended provider accounts are never discoverable.
                    // This is separate from the active-service filter below.
                    bool.filter(activeProviderFilter());

                    // TEXT SEARCH
                    if (hasText(criteria.query())) {
                        String searchTerm = criteria.query().trim();

                        bool.should(s -> s.multiMatch(m -> m
                                .query(searchTerm)
                                .fields(
                                        "providerName^4",
                                        "description^2"
                                )
                                .fuzziness("AUTO")
                        ));

                        bool.should(s -> s.nested(nested -> nested
                                .path("services")
                                .query(nestedQuery ->
                                        nestedQuery.multiMatch(m -> m
                                                .query(searchTerm)
                                                .fields(
                                                        "services.serviceName^4",
                                                        "services.categoryName^3"
                                                )
                                                .fuzziness("AUTO")
                                        )
                                )
                        ));

                        bool.should(s -> s.matchPhrasePrefix(m -> m
                                .field("providerName")
                                .query(searchTerm)
                                .boost(5.0f)
                        ));

                        bool.should(s -> s.nested(nested -> nested
                                .path("services")
                                .query(nestedQuery ->
                                        nestedQuery.bool(serviceSearch -> {
                                            serviceSearch.should(ss ->
                                                    ss.matchPhrasePrefix(m -> m
                                                            .field("services.serviceName")
                                                            .query(searchTerm)
                                                            .boost(5.0f)
                                                    )
                                            );

                                            serviceSearch.should(ss ->
                                                    ss.matchPhrasePrefix(m -> m
                                                            .field("services.categoryName")
                                                            .query(searchTerm)
                                                            .boost(4.0f)
                                                    )
                                            );

                                            serviceSearch.minimumShouldMatch("1");
                                            return serviceSearch;
                                        })
                                )
                        ));

                        bool.minimumShouldMatch("1");
                    }

                    // ACTIVE SERVICE FILTER
                    // This means at least one provider service is active.
                    // It does not represent provider account status.
                    if (Boolean.TRUE.equals(criteria.active())) {
                        bool.filter(f -> f.nested(nested -> nested
                                .path("services")
                                .query(nestedQuery ->
                                        nestedQuery.term(t -> t
                                                .field("services.active")
                                                .value(true)
                                        )
                                )
                        ));
                    }

                    // VERIFIED FILTER
                    if (criteria.verified() != null) {
                        bool.filter(f -> f.term(t -> t
                                .field("verified")
                                .value(criteria.verified())
                        ));
                    }

                    // MINIMUM RATING FILTER
                    if (criteria.minRating() != null) {
                        bool.filter(f -> f.range(r -> r
                                .field("rating")
                                .gte(JsonData.of(criteria.minRating()))
                        ));
                    }

                    // CITY OR STATE
                    if (hasText(criteria.city()) || hasText(criteria.state())) {
                        bool.filter(f -> f.bool(location -> {
                            if (hasText(criteria.city())) {
                                location.should(s -> s.term(t -> t
                                        .field("city.keyword")
                                        .value(criteria.city().trim())
                                        .caseInsensitive(true)
                                ));
                            }

                            if (hasText(criteria.state())) {
                                location.should(s -> s.term(t -> t
                                        .field("state.keyword")
                                        .value(criteria.state().trim())
                                        .caseInsensitive(true)
                                ));
                            }

                            location.minimumShouldMatch("1");
                            return location;
                        }));
                    }

                    // COUNTRY
                    if (hasText(criteria.country())) {
                        bool.filter(f -> f.term(t -> t
                                .field("country.keyword")
                                .value(criteria.country().trim())
                                .caseInsensitive(true)
                        ));
                    }

                    // COUNTRY CODE
                    if (hasText(criteria.countryCode())) {
                        bool.filter(f -> f.term(t -> t
                                .field("countryCode.keyword")
                                .value(criteria.countryCode().trim())
                                .caseInsensitive(true)
                        ));
                    }

                    // SERVICE FILTERS
                    // All service conditions apply to the same nested service.
                    if (hasServiceFilters(criteria)) {
                        bool.filter(f -> f.nested(nested -> nested
                                .path("services")
                                .query(nestedQuery ->
                                        nestedQuery.bool(serviceBool -> {

                                            if (criteria.categoryId() != null) {
                                                serviceBool.filter(sf -> sf.term(t -> t
                                                        .field("services.categoryId")
                                                        .value(criteria.categoryId().toString())
                                                ));
                                            }

                                            if (criteria.serviceItemId() != null) {
                                                serviceBool.filter(sf -> sf.term(t -> t
                                                        .field("services.serviceItemId")
                                                        .value(criteria.serviceItemId().toString())
                                                ));
                                            }

                                            if (criteria.minPrice() != null) {
                                                serviceBool.filter(sf -> sf.range(r -> r
                                                        .field("services.price")
                                                        .gte(JsonData.of(criteria.minPrice()))
                                                ));
                                            }

                                            if (criteria.maxPrice() != null) {
                                                serviceBool.filter(sf -> sf.range(r -> r
                                                        .field("services.price")
                                                        .lte(JsonData.of(criteria.maxPrice()))
                                                ));
                                            }

                                            return serviceBool;
                                        })
                                )
                        ));
                    }

                    return bool;
                }))
                .withPageable(PageRequest.of(
                        criteria.page(),
                        criteria.size()
                ));

        applySort(queryBuilder, criteria);

        SearchHits<ProviderSearchDocumentEntity> hits =
                elasticsearchOperations.search(
                        queryBuilder.build(),
                        ProviderSearchDocumentEntity.class
                );

        List<ProviderSearchDocument> content =
                hits.getSearchHits()
                        .stream()
                        .map(hit -> toDomain(hit.getContent()))
                        .toList();

        long totalElements = hits.getTotalHits();

        int totalPages = totalElements == 0
                ? 0
                : (int) Math.ceil(
                (double) totalElements / criteria.size()
        );

        return new SearchResult<>(
                content,
                criteria.page(),
                criteria.size(),
                totalElements,
                totalPages
        );
    }

    @Override
    public List<ProviderSearchDocument> findByServiceCategoryId(
            UUID categoryId
    ) {
        NativeQuery searchQuery = NativeQuery.builder()
                .withQuery(q -> q.bool(bool -> bool
                        .filter(activeProviderFilter())
                        .filter(f -> f.nested(nested -> nested
                                .path("services")
                                .query(nestedQuery ->
                                        nestedQuery.term(t -> t
                                                .field("services.categoryId")
                                                .value(categoryId.toString())
                                        )
                                )
                        ))
                ))
                .build();

        SearchHits<ProviderSearchDocumentEntity> hits =
                elasticsearchOperations.search(
                        searchQuery,
                        ProviderSearchDocumentEntity.class
                );

        return hits.getSearchHits()
                .stream()
                .map(hit -> toDomain(hit.getContent()))
                .toList();
    }

    @Override
    public List<String> autocomplete(String query) {
        if (!hasText(query)) {
            return List.of();
        }

        NativeQuery searchQuery = NativeQuery.builder()
                .withQuery(q -> q.bool(bool -> {
                    bool.filter(activeProviderFilter());

                    bool.should(s -> s.matchPhrasePrefix(m -> m
                            .field("providerName")
                            .query(query.trim())
                    ));

                    bool.should(s -> s.nested(nested -> nested
                            .path("services")
                            .query(nestedQuery ->
                                    nestedQuery.matchPhrasePrefix(m -> m
                                            .field("services.serviceName")
                                            .query(query.trim())
                                    )
                            )
                    ));

                    bool.should(s -> s.nested(nested -> nested
                            .path("services")
                            .query(nestedQuery ->
                                    nestedQuery.matchPhrasePrefix(m -> m
                                            .field("services.categoryName")
                                            .query(query.trim())
                                    )
                            )
                    ));

                    bool.minimumShouldMatch("1");
                    return bool;
                }))
                .withMaxResults(10)
                .build();

        SearchHits<ProviderSearchDocumentEntity> hits =
                elasticsearchOperations.search(
                        searchQuery,
                        ProviderSearchDocumentEntity.class
                );

        return hits.getSearchHits()
                .stream()
                .map(hit -> hit.getContent().getProviderName())
                .distinct()
                .limit(10)
                .toList();
    }

    @Override
    public void deleteByProviderId(UUID providerId) {
        elasticsearchOperations.delete(
                providerId.toString(),
                ProviderSearchDocumentEntity.class
        );
    }

    private Query activeProviderFilter() {
        /*
         * Legacy documents may not contain accountActive yet.
         * Treat a missing field as active so existing providers do not
         * disappear before their next projection update.
         *
         * Explicit false values are always excluded.
         */
        return Query.of(q -> q.bool(bool -> bool
                .should(s -> s.term(t -> t
                        .field("accountActive")
                        .value(true)
                ))
                .should(s -> s.bool(missing -> missing
                        .mustNot(m -> m.exists(e -> e
                                .field("accountActive")
                        ))
                ))
                .minimumShouldMatch("1")
        ));
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private boolean hasServiceFilters(ProviderSearchCriteria criteria) {
        return criteria.categoryId() != null
                || criteria.serviceItemId() != null
                || criteria.minPrice() != null
                || criteria.maxPrice() != null;
    }

    private void applySort(
            NativeQueryBuilder queryBuilder,
            ProviderSearchCriteria criteria
    ) {
        switch (criteria.sort()) {
            case "rating" -> {
                queryBuilder.withSort(SortOptions.of(s -> s
                        .field(f -> f
                                .field("rating")
                                .order(SortOrder.Desc)
                                .missing("_last")
                        )
                ));

                queryBuilder.withSort(SortOptions.of(s -> s
                        .field(f -> f
                                .field("reviewCount")
                                .order(SortOrder.Desc)
                        )
                ));
            }

            case "price_low" -> queryBuilder.withSort(SortOptions.of(s -> s
                    .field(f -> f
                            .field("services.price")
                            .order(SortOrder.Asc)
                            .nested(n -> n.path("services"))
                    )
            ));

            case "price_high" -> queryBuilder.withSort(SortOptions.of(s -> s
                    .field(f -> f
                            .field("services.price")
                            .order(SortOrder.Desc)
                            .nested(n -> n.path("services"))
                    )
            ));

            case "relevance" -> {
                // Elasticsearch relevance score.
            }

            default -> {
                // Unknown sort values use relevance.
            }
        }
    }

    private ProviderSearchDocumentEntity toEntity(
            ProviderSearchDocument document
    ) {
        List<ProviderSearchDocumentEntity.ServiceSearchItem> services =
                new ArrayList<>();

        if (document.getServices() != null) {
            for (ProviderSearchDocument.ServiceSearchItem service :
                    document.getServices()) {
                services.add(
                        new ProviderSearchDocumentEntity.ServiceSearchItem(
                                service.providerServiceId(),
                                service.serviceItemId(),
                                service.serviceName(),
                                service.categoryId(),
                                service.categoryName(),
                                service.price(),
                                service.active(),
                                service.serviceMode()
                        )
                );
            }
        }

        return new ProviderSearchDocumentEntity(
                document.getProviderId(),
                document.getProviderName(),
                document.getDescription(),
                document.getYearsOfExperience(),
                buildLocationLabel(document),
                document.getAddressLine1(),
                document.getAddressLine2(),
                document.getCity(),
                document.getState(),
                document.getCountry(),
                document.getCountryCode(),
                document.getPostalCode(),
                document.getLandmark(),
                document.getLatitude(),
                document.getLongitude(),
                document.getRating(),
                document.getReviewCount(),
                document.isVerified(),
                document.getProfilePhotoMediaId(),
                services,
                document.isAccountActive(),
                document.getAccountStatusVersion()
        );
    }

    private ProviderSearchDocument toDomain(
            ProviderSearchDocumentEntity entity
    ) {
        List<ProviderSearchDocument.ServiceSearchItem> services =
                new ArrayList<>();

        if (entity.getServices() != null) {
            for (ProviderSearchDocumentEntity.ServiceSearchItem service :
                    entity.getServices()) {
                services.add(
                        new ProviderSearchDocument.ServiceSearchItem(
                                service.getProviderServiceId(),
                                service.getServiceItemId(),
                                service.getServiceName(),
                                service.getCategoryId(),
                                service.getCategoryName(),
                                service.getPrice(),
                                service.isActive(),
                                service.getServiceMode()
                        )
                );
            }
        }

        return new ProviderSearchDocument(
                entity.getProviderId(),
                entity.getProviderName(),
                entity.getDescription(),
                entity.getYearsOfExperience(),
                entity.getLocation(),
                entity.getAddressLine1(),
                entity.getAddressLine2(),
                entity.getCity(),
                entity.getState(),
                entity.getCountry(),
                entity.getCountryCode(),
                entity.getPostalCode(),
                entity.getLandmark(),
                entity.getLatitude(),
                entity.getLongitude(),
                entity.getRating(),
                entity.getReviewCount(),
                entity.isVerified(),
                entity.getProfilePhotoMediaId(),
                services,
                entity.isAccountActive(),
                entity.getAccountStatusVersion()
        );
    }

    private String buildLocationLabel(ProviderSearchDocument document) {
        return Stream.of(
                        document.getCity(),
                        document.getState(),
                        document.getCountry()
                )
                .filter(value -> value != null && !value.isBlank())
                .collect(java.util.stream.Collectors.joining(", "));
    }
}