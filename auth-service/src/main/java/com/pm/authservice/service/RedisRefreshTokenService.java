package com.pm.authservice.service;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Component
public class RedisRefreshTokenService {

    /*
     * Atomically stores a refresh token and registers it
     * in the user's active-token set.
     *
     * Returns:
     * 1 = stored successfully
     * 0 = token already exists
     */
    private static final DefaultRedisScript<Long> STORE_SCRIPT;

    /*
     * Atomically consumes the old refresh token and
     * registers its replacement.
     *
     * Returns:
     * 1  = rotation succeeded
     * 0  = old token does not exist
     * -1 = old token belongs to another user
     * -2 = replacement token already exists
     */
    private static final DefaultRedisScript<Long> ROTATE_SCRIPT;

    /*
     * Atomically removes a token from Redis and
     * removes its membership from the user's token set.
     */
    private static final DefaultRedisScript<Long> DELETE_SCRIPT;

    /*
     * Atomically removes all refresh tokens belonging
     * to a user and deletes the user's token set.
     */
    private static final DefaultRedisScript<Long> DELETE_ALL_SCRIPT;

    static {

        STORE_SCRIPT = new DefaultRedisScript<>();
        STORE_SCRIPT.setScriptText("""
                if redis.call('EXISTS', KEYS[1]) == 1 then
                    return 0
                end

                redis.call(
                    'SET',
                    KEYS[1],
                    ARGV[1],
                    'PX',
                    ARGV[2]
                )

                redis.call('SADD', KEYS[2], ARGV[3])
                redis.call('PEXPIRE', KEYS[2], ARGV[2])

                return 1
                """);
        STORE_SCRIPT.setResultType(Long.class);


        ROTATE_SCRIPT = new DefaultRedisScript<>();
        ROTATE_SCRIPT.setScriptText("""
                local storedUserId = redis.call('GET', KEYS[1])

                if not storedUserId then
                    return 0
                end

                if storedUserId ~= ARGV[1] then
                    return -1
                end

                if redis.call('EXISTS', KEYS[3]) == 1 then
                    return -2
                end

                redis.call('DEL', KEYS[1])
                redis.call('SREM', KEYS[2], ARGV[2])

                redis.call(
                    'SET',
                    KEYS[3],
                    ARGV[1],
                    'PX',
                    ARGV[4]
                )

                redis.call('SADD', KEYS[2], ARGV[3])
                redis.call('PEXPIRE', KEYS[2], ARGV[4])

                return 1
                """);
        ROTATE_SCRIPT.setResultType(Long.class);


        DELETE_SCRIPT = new DefaultRedisScript<>();
        DELETE_SCRIPT.setScriptText("""
                local storedUserId = redis.call('GET', KEYS[1])

                if not storedUserId then
                    return 0
                end

                local userKey = 'user:' .. storedUserId .. ':tokens'

                redis.call('SREM', userKey, ARGV[1])
                redis.call('DEL', KEYS[1])

                return 1
                """);
        DELETE_SCRIPT.setResultType(Long.class);


        DELETE_ALL_SCRIPT = new DefaultRedisScript<>();
        DELETE_ALL_SCRIPT.setScriptText("""
                local tokens = redis.call('SMEMBERS', KEYS[1])

                for _, token in ipairs(tokens) do
                    redis.call('DEL', 'refresh:' .. token)
                end

                redis.call('DEL', KEYS[1])

                return #tokens
                """);
        DELETE_ALL_SCRIPT.setResultType(Long.class);
    }

    private final StringRedisTemplate redisTemplate;

    public RedisRefreshTokenService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    private String tokenKey(String token) {
        return "refresh:" + token;
    }

    private String userKey(UUID userId) {
        return "user:" + userId + ":tokens";
    }

    /**
     * Stores a refresh token and registers it
     * in the user's active-token set atomically.
     */
    public void store(
            String token,
            UUID userId,
            long expiryMillis
    ) {

        validateToken(token);
        Objects.requireNonNull(userId, "User ID must not be null");
        validateExpiry(expiryMillis);

        Long result = redisTemplate.execute(
                STORE_SCRIPT,
                List.of(
                        tokenKey(token),
                        userKey(userId)
                ),
                userId.toString(),
                Long.toString(expiryMillis),
                token
        );

        if (!Long.valueOf(1L).equals(result)) {
            throw new IllegalStateException(
                    "Refresh token already exists in Redis"
            );
        }
    }

    /**
     * Retrieves the user ID associated with a refresh token.
     */
    public String getUserId(String token) {

        validateToken(token);

        return redisTemplate.opsForValue()
                .get(tokenKey(token));
    }

    /**
     * Atomically consumes an old refresh token
     * and stores its replacement.
     *
     * This prevents two simultaneous requests
     * from successfully rotating the same token.
     */
    public boolean rotate(
            String oldToken,
            String newToken,
            UUID userId,
            long expiryMillis
    ) {

        validateToken(oldToken);
        validateToken(newToken);

        Objects.requireNonNull(userId, "User ID must not be null");
        validateExpiry(expiryMillis);

        if (oldToken.equals(newToken)) {
            throw new IllegalArgumentException(
                    "Old and new refresh tokens must be different"
            );
        }

        Long result = redisTemplate.execute(
                ROTATE_SCRIPT,
                List.of(
                        tokenKey(oldToken),
                        userKey(userId),
                        tokenKey(newToken)
                ),
                userId.toString(),
                oldToken,
                newToken,
                Long.toString(expiryMillis)
        );

        return Long.valueOf(1L).equals(result);
    }

    /**
     * Atomically revokes one refresh token.
     *
     * Other devices belonging to the same user
     * remain authenticated.
     */
    public void delete(String token) {

        validateToken(token);

        redisTemplate.execute(
                DELETE_SCRIPT,
                List.of(tokenKey(token)),
                token
        );
    }

    /**
     * Atomically revokes every refresh token
     * belonging to a user.
     */
    public void deleteByUserId(UUID userId) {

        Objects.requireNonNull(userId, "User ID must not be null");

        redisTemplate.execute(
                DELETE_ALL_SCRIPT,
                List.of(userKey(userId))
        );
    }

    private void validateToken(String token) {

        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException(
                    "Refresh token must not be blank"
            );
        }
    }

    private void validateExpiry(long expiryMillis) {

        if (expiryMillis <= 0) {
            throw new IllegalArgumentException(
                    "Refresh-token expiry must be positive"
            );
        }
    }
}
