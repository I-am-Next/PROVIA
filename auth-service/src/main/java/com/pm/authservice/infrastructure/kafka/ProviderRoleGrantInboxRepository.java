package com.pm.authservice.infrastructure.kafka;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public class ProviderRoleGrantInboxRepository {

    private final JdbcTemplate jdbcTemplate;

    public ProviderRoleGrantInboxRepository(
            JdbcTemplate jdbcTemplate
    ) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Returns 1 when this event is being processed for the first time.
     * Returns 0 when the event has already been processed.
     */
    public int insertIfAbsent(
            UUID eventId,
            UUID providerId,
            UUID authUserId
    ) {
        return jdbcTemplate.update(
                """
                INSERT INTO provider_role_grant_inbox (
                    event_id,
                    provider_id,
                    auth_user_id,
                    processed_at
                )
                VALUES (?, ?, ?, CURRENT_TIMESTAMP)
                ON CONFLICT (event_id) DO NOTHING
                """,
                eventId,
                providerId,
                authUserId
        );
    }
}