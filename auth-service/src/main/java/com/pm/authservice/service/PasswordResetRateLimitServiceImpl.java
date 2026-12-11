package com.pm.authservice.service;

import com.pm.authservice.config.PasswordResetProperties;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;

@Service
public class PasswordResetRateLimitServiceImpl
        implements PasswordResetRateLimitService {

    private static final int MAX_COMPLETION_ATTEMPTS_PER_HOUR = 20;

    private static final DefaultRedisScript<Long> REQUEST_SCRIPT =
            new DefaultRedisScript<>("""
                    local emailCooldownKey = KEYS[1]
                    local emailHourlyKey = KEYS[2]
                    local ipCooldownKey = KEYS[3]
                    local ipHourlyKey = KEYS[4]

                    local cooldownSeconds = tonumber(ARGV[1])
                    local emailMaxRequests = tonumber(ARGV[2])
                    local ipMaxRequests = tonumber(ARGV[3])

                    if redis.call('EXISTS', emailCooldownKey) == 1 then
                        return 0
                    end

                    if redis.call('EXISTS', ipCooldownKey) == 1 then
                        return 0
                    end

                    local emailCount =
                        tonumber(redis.call('GET', emailHourlyKey) or '0')

                    local ipCount =
                        tonumber(redis.call('GET', ipHourlyKey) or '0')

                    if emailCount >= emailMaxRequests then
                        return 0
                    end

                    if ipCount >= ipMaxRequests then
                        return 0
                    end

                    redis.call(
                        'SET',
                        emailCooldownKey,
                        '1',
                        'EX',
                        cooldownSeconds
                    )

                    redis.call(
                        'SET',
                        ipCooldownKey,
                        '1',
                        'EX',
                        cooldownSeconds
                    )

                    emailCount = redis.call('INCR', emailHourlyKey)
                    ipCount = redis.call('INCR', ipHourlyKey)

                    if emailCount == 1 then
                        redis.call('EXPIRE', emailHourlyKey, 3600)
                    end

                    if ipCount == 1 then
                        redis.call('EXPIRE', ipHourlyKey, 3600)
                    end

                    return 1
                    """, Long.class);

    private static final DefaultRedisScript<Long> COMPLETION_SCRIPT =
            new DefaultRedisScript<>("""
                    local hourlyKey = KEYS[1]
                    local maxAttempts = tonumber(ARGV[1])

                    local count =
                        tonumber(redis.call('GET', hourlyKey) or '0')

                    if count >= maxAttempts then
                        return 0
                    end

                    count = redis.call('INCR', hourlyKey)

                    if count == 1 then
                        redis.call('EXPIRE', hourlyKey, 3600)
                    end

                    return 1
                    """, Long.class);

    private final StringRedisTemplate redisTemplate;
    private final PasswordResetProperties properties;

    public PasswordResetRateLimitServiceImpl(
            StringRedisTemplate redisTemplate,
            PasswordResetProperties properties
    ) {
        this.redisTemplate = redisTemplate;
        this.properties = properties;
    }

    @Override
    public boolean isRequestAllowed(
            String normalizedEmail,
            String sourceIp
    ) {
        String emailHash = sha256(normalizedEmail);
        String ipHash = sha256(normalizeIp(sourceIp));

        Long result = redisTemplate.execute(
                REQUEST_SCRIPT,
                List.of(
                        "auth:password-reset:cooldown:email:" + emailHash,
                        "auth:password-reset:hourly:email:" + emailHash,
                        "auth:password-reset:cooldown:ip:" + ipHash,
                        "auth:password-reset:hourly:ip:" + ipHash
                ),
                Long.toString(properties.requestCooldownSeconds()),
                Integer.toString(properties.maxRequestsPerHour()),
                Integer.toString(properties.maxRequestsPerHour() * 5)
        );

        return Long.valueOf(1L).equals(result);
    }

    @Override
    public boolean isCompletionAllowed(String sourceIp) {
        String ipHash = sha256(normalizeIp(sourceIp));

        Long result = redisTemplate.execute(
                COMPLETION_SCRIPT,
                List.of(
                        "auth:password-reset:complete:ip:" + ipHash
                ),
                Integer.toString(MAX_COMPLETION_ATTEMPTS_PER_HOUR)
        );

        return Long.valueOf(1L).equals(result);
    }

    private String normalizeIp(String sourceIp) {
        return sourceIp == null || sourceIp.isBlank()
                ? "unknown"
                : sourceIp.trim();
    }

    private String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            return HexFormat.of().formatHex(
                    digest.digest(
                            value.getBytes(StandardCharsets.UTF_8)
                    )
            );

        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "SHA-256 is unavailable.",
                    exception
            );
        }
    }
}
