package com.pm.apigateway.service;

import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.Collections;
import java.util.HexFormat;

@Service
public class RedisRateLimiterService {

    private static final int DEFAULT_MAX_REQUESTS = 60;

    private static final Duration DEFAULT_WINDOW =
            Duration.ofMinutes(1);

    private static final String REDIS_KEY_PREFIX =
            "provia:gateway:rate-limit:";

    private static final DefaultRedisScript<Long> RATE_LIMIT_SCRIPT =
            new DefaultRedisScript<>(
                    """
                    local count = redis.call('INCR', KEYS[1])
                    local ttl = redis.call('PTTL', KEYS[1])

                    if count == 1 or ttl < 0 then
                        redis.call('PEXPIRE', KEYS[1], ARGV[1])
                    end

                    return count
                    """,
                    Long.class
            );

    private final ReactiveStringRedisTemplate redisTemplate;

    public RedisRateLimiterService(
            ReactiveStringRedisTemplate redisTemplate
    ) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * Default application limit:
     * 60 requests per minute per identity key.
     */
    public Mono<Boolean> isAllowed(String key) {

        return isAllowed(
                key,
                DEFAULT_MAX_REQUESTS,
                DEFAULT_WINDOW
        );
    }

    /**
     * Atomically increments a Redis counter and checks
     * whether the supplied identity remains within its limit.
     *
     * Redis failures are propagated. The caller must not
     * silently treat a Redis failure as permission to proceed.
     */
    public Mono<Boolean> isAllowed(
            String key,
            int maxRequests,
            Duration window
    ) {

        if (key == null || key.isBlank()) {
            return Mono.error(
                    new IllegalArgumentException(
                            "Rate-limit key must not be blank"
                    )
            );
        }

        if (maxRequests < 1) {
            return Mono.error(
                    new IllegalArgumentException(
                            "Maximum requests must be greater than zero"
                    )
            );
        }

        if (window == null) {
            return Mono.error(
                    new IllegalArgumentException(
                            "Rate-limit window must not be null"
                    )
            );
        }

        if (window.isZero() || window.isNegative()) {
            return Mono.error(
                    new IllegalArgumentException(
                            "Rate-limit window must be positive"
                    )
            );
        }

        final long windowMillis;

        try {
            windowMillis = window.toMillis();
        } catch (ArithmeticException exception) {
            return Mono.error(
                    new IllegalArgumentException(
                            "Rate-limit window is too large",
                            exception
                    )
            );
        }

        if (windowMillis < 1) {
            return Mono.error(
                    new IllegalArgumentException(
                            "Rate-limit window must be at least one millisecond"
                    )
            );
        }

        final String redisKey;

        try {
            redisKey = buildRedisKey(
                    key,
                    maxRequests,
                    windowMillis
            );
        } catch (IllegalStateException exception) {
            return Mono.error(exception);
        }

        return redisTemplate.execute(
                        RATE_LIMIT_SCRIPT,
                        Collections.singletonList(redisKey),
                        Long.toString(windowMillis)
                )
                .next()
                .map(count -> count <= maxRequests)
                .switchIfEmpty(
                        Mono.error(
                                new IllegalStateException(
                                        "Redis rate limiter returned no result"
                                )
                        )
                );
    }

    private String buildRedisKey(
            String identityKey,
            int maxRequests,
            long windowMillis
    ) {

        return REDIS_KEY_PREFIX
                + maxRequests
                + ":"
                + windowMillis
                + ":"
                + sha256(identityKey);
    }

    private String sha256(String value) {

        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    value.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "SHA-256 is not available",
                    exception
            );
        }
    }
}
