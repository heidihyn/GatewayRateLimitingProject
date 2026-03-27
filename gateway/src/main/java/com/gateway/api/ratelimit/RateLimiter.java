package com.gateway.api.ratelimit;

import com.gateway.api.config.GatewayConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.concurrent.TimeUnit;

/**
 * Sliding window counter rate limiter backed by Redis.
 * Uses a Lua script for atomic increment + TTL to prevent race conditions.
 */
@Component
public class RateLimiter {

    private static final Logger log = LoggerFactory.getLogger(RateLimiter.class);

    private final StringRedisTemplate redisTemplate;
    private final GatewayConfig config;

    private static final String LUA_SCRIPT = """
            local key = KEYS[1]
            local limit = tonumber(ARGV[1])
            local window = tonumber(ARGV[2])
            local current = tonumber(redis.call('GET', key) or '0')
            if current >= limit then
                return 0
            end
            current = redis.call('INCR', key)
            if current == 1 then
                redis.call('EXPIRE', key, window)
            end
            return limit - current
            """;

    private final DefaultRedisScript<Long> rateLimitScript;

    public RateLimiter(StringRedisTemplate redisTemplate, GatewayConfig config) {
        this.redisTemplate = redisTemplate;
        this.config = config;
        this.rateLimitScript = new DefaultRedisScript<>(LUA_SCRIPT, Long.class);
    }

    /**
     * Check if a request is allowed under the rate limit.
     * @return remaining requests, or -1 if rate limit exceeded
     */
    public long tryAcquire(String userId, String endpoint) {
        int limit = config.getRateLimit().getPerEndpoint()
                .getOrDefault(endpoint, config.getRateLimit().getRequestsPerMinute());

        String key = "rate_limit:" + userId + ":" + endpoint;

        try {
            Long remaining = redisTemplate.execute(rateLimitScript,
                    Collections.singletonList(key),
                    String.valueOf(limit),
                    String.valueOf(60)); // 60 second window

            if (remaining == null || remaining < 0) {
                return -1;
            }
            return remaining;
        } catch (Exception e) {
            log.error("Redis rate limit check failed, allowing request: {}", e.getMessage());
            return limit; // Fail open
        }
    }

    public int getLimit(String endpoint) {
        return config.getRateLimit().getPerEndpoint()
                .getOrDefault(endpoint, config.getRateLimit().getRequestsPerMinute());
    }

    public long getTtl(String userId, String endpoint) {
        String key = "rate_limit:" + userId + ":" + endpoint;
        try {
            Long ttl = redisTemplate.getExpire(key, TimeUnit.SECONDS);
            return ttl != null ? ttl : 60;
        } catch (Exception e) {
            return 60;
        }
    }
}
