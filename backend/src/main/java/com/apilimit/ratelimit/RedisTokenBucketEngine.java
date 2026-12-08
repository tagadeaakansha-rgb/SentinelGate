package com.apilimit.ratelimit;

import com.apilimit.config.RateLimiterProperties;
import com.apilimit.domain.enums.RequestDecision;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Primary;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

/**
 * Primary distributed rate limiter powered by Redis + atomic Lua scripts for both
 * Token Bucket throttling and per-user concurrent request enforcement.
 * Includes automatic circuit-breaker fallback to InMemoryTokenBucketEngine if configured.
 */
@Primary
@Component
public class RedisTokenBucketEngine implements TokenBucketEngine {

    private static final Logger log = LoggerFactory.getLogger(RedisTokenBucketEngine.class);
    private static final String BUCKET_PREFIX = "rl:tb:";
    private static final String CONCURRENCY_PREFIX = "rl:conc:";

    private final StringRedisTemplate redisTemplate;
    @SuppressWarnings("rawtypes")
    private final DefaultRedisScript<List> tokenBucketScript;
    @SuppressWarnings("rawtypes")
    private final DefaultRedisScript<List> concurrencyScript;
    private final RateLimiterProperties properties;
    private final InMemoryTokenBucketEngine fallbackEngine;

    private volatile boolean redisHealthy = true;

    @SuppressWarnings("rawtypes")
    public RedisTokenBucketEngine(
        StringRedisTemplate redisTemplate,
        DefaultRedisScript<List> tokenBucketScript,
        DefaultRedisScript<List> concurrencyScript,
        RateLimiterProperties properties,
        InMemoryTokenBucketEngine fallbackEngine
    ) {
        this.redisTemplate = redisTemplate;
        this.tokenBucketScript = tokenBucketScript;
        this.concurrencyScript = concurrencyScript;
        this.properties = properties;
        this.fallbackEngine = fallbackEngine;
    }

    private boolean shouldUseRedis() {
        return "redis".equalsIgnoreCase(properties.getEngine());
    }

    @Override
    public RateLimitDecision evaluateAndAcquire(
        String clientId,
        String ruleKey,
        String ruleName,
        int capacity,
        double refillRatePerSecond,
        int maxConcurrent
    ) {
        if (!shouldUseRedis()) {
            return fallbackEngine.evaluateAndAcquire(clientId, ruleKey, ruleName, capacity, refillRatePerSecond, maxConcurrent);
        }

        try {
            String concKey = CONCURRENCY_PREFIX + clientId;
            List<?> concRes = redisTemplate.execute(
                concurrencyScript,
                Collections.singletonList(concKey),
                "ACQUIRE",
                String.valueOf(maxConcurrent),
                String.valueOf(properties.getConcurrencyLeaseSeconds())
            );

            long concAllowed = toLong(concRes, 0, 0L);
            int activeConcurrent = (int) toLong(concRes, 1, 0L);

            if (concAllowed == 0L) {
                BucketStateSnapshot snap = inspectRedisBucket(clientId, ruleKey, ruleName, capacity, refillRatePerSecond, maxConcurrent);
                redisHealthy = true;
                return new RateLimitDecision(
                    false,
                    RequestDecision.BLOCKED_CONCURRENCY,
                    (int) Math.floor(snap.availableTokens()),
                    capacity,
                    refillRatePerSecond,
                    activeConcurrent,
                    maxConcurrent,
                    250L,
                    0L,
                    ruleName,
                    getEngineName(),
                    "Concurrent request limit exceeded (" + activeConcurrent + "/" + maxConcurrent + ")"
                );
            }

            String bucketKey = BUCKET_PREFIX + ruleKey + ":" + clientId;
            long nowMs = System.currentTimeMillis();
            List<?> tbRes = redisTemplate.execute(
                tokenBucketScript,
                Collections.singletonList(bucketKey),
                String.valueOf(capacity),
                String.valueOf(refillRatePerSecond),
                String.valueOf(nowMs),
                "1",
                String.valueOf(properties.getBucketTtlSeconds())
            );

            long tbAllowed = toLong(tbRes, 0, 1L);
            int remaining = (int) toLong(tbRes, 1, 0L);
            long resetAfterMs = toLong(tbRes, 2, 0L);
            long retryAfterMs = toLong(tbRes, 3, 0L);
            redisHealthy = true;

            if (tbAllowed == 1L) {
                return new RateLimitDecision(
                    true,
                    RequestDecision.ALLOWED,
                    remaining,
                    capacity,
                    refillRatePerSecond,
                    activeConcurrent,
                    maxConcurrent,
                    0L,
                    resetAfterMs,
                    ruleName,
                    getEngineName(),
                    "Request permitted"
                );
            } else {
                releaseConcurrency(clientId);
                return new RateLimitDecision(
                    false,
                    RequestDecision.BLOCKED_RATE_LIMIT,
                    remaining,
                    capacity,
                    refillRatePerSecond,
                    Math.max(0, activeConcurrent - 1),
                    maxConcurrent,
                    retryAfterMs,
                    resetAfterMs,
                    ruleName,
                    getEngineName(),
                    "Token bucket exhausted (" + remaining + "/" + capacity + " tokens)"
                );
            }
        } catch (Exception ex) {
            redisHealthy = false;
            if (properties.isFallbackToInMemory()) {
                log.warn("Redis unavailable ({}), falling back to in-memory Token Bucket engine", ex.getMessage());
                return fallbackEngine.evaluateAndAcquire(clientId, ruleKey, ruleName, capacity, refillRatePerSecond, maxConcurrent);
            }
            throw ex;
        }
    }

    @Override
    public void releaseConcurrency(String clientId) {
        if (!shouldUseRedis()) {
            fallbackEngine.releaseConcurrency(clientId);
            return;
        }
        try {
            String concKey = CONCURRENCY_PREFIX + clientId;
            redisTemplate.execute(
                concurrencyScript,
                Collections.singletonList(concKey),
                "RELEASE",
                "0",
                String.valueOf(properties.getConcurrencyLeaseSeconds())
            );
        } catch (Exception ex) {
            if (properties.isFallbackToInMemory()) {
                fallbackEngine.releaseConcurrency(clientId);
            }
        }
    }

    @Override
    public BucketStateSnapshot inspectState(
        String clientId,
        String ruleKey,
        String ruleName,
        int capacity,
        double refillRatePerSecond,
        int maxConcurrent
    ) {
        if (!shouldUseRedis()) {
            return fallbackEngine.inspectState(clientId, ruleKey, ruleName, capacity, refillRatePerSecond, maxConcurrent);
        }
        try {
            return inspectRedisBucket(clientId, ruleKey, ruleName, capacity, refillRatePerSecond, maxConcurrent);
        } catch (Exception ex) {
            if (properties.isFallbackToInMemory()) {
                return fallbackEngine.inspectState(clientId, ruleKey, ruleName, capacity, refillRatePerSecond, maxConcurrent);
            }
            throw ex;
        }
    }

    @Override
    public void resetClient(String clientId) {
        fallbackEngine.resetClient(clientId);
        if (!shouldUseRedis()) {
            return;
        }
        try {
            redisTemplate.delete(CONCURRENCY_PREFIX + clientId);
            Set<String> bucketKeys = redisTemplate.keys(BUCKET_PREFIX + "*:" + clientId);
            if (bucketKeys != null && !bucketKeys.isEmpty()) {
                redisTemplate.delete(bucketKeys);
            }
        } catch (Exception ex) {
            log.warn("Failed to clear Redis keys for client {}: {}", clientId, ex.getMessage());
        }
    }

    @Override
    public String getEngineName() {
        if (!shouldUseRedis()) {
            return "in-memory";
        }
        return redisHealthy ? "redis-lua" : "in-memory (redis-fallback)";
    }

    private BucketStateSnapshot inspectRedisBucket(
        String clientId,
        String ruleKey,
        String ruleName,
        int capacity,
        double refillRatePerSecond,
        int maxConcurrent
    ) {
        String bucketKey = BUCKET_PREFIX + ruleKey + ":" + clientId;
        Map<Object, Object> entries = redisTemplate.opsForHash().entries(bucketKey);
        double tokens = capacity;
        if (entries != null && entries.containsKey("tokens") && entries.containsKey("last_refill")) {
            double storedTokens = Double.parseDouble(entries.get("tokens").toString());
            long lastRefill = Long.parseLong(entries.get("last_refill").toString());
            long elapsedMs = Math.max(0L, System.currentTimeMillis() - lastRefill);
            tokens = Math.min(capacity, storedTokens + (elapsedMs / 1000.0) * refillRatePerSecond);
        }
        String concVal = redisTemplate.opsForValue().get(CONCURRENCY_PREFIX + clientId);
        int active = concVal != null ? Integer.parseInt(concVal) : 0;
        return new BucketStateSnapshot(
            clientId,
            ruleName,
            Math.round(tokens * 100.0) / 100.0,
            capacity,
            refillRatePerSecond,
            active,
            maxConcurrent,
            getEngineName()
        );
    }

    private long toLong(List<?> list, int index, long defaultVal) {
        if (list == null || index >= list.size() || list.get(index) == null) {
            return defaultVal;
        }
        Object val = list.get(index);
        if (val instanceof Number n) {
            return n.longValue();
        }
        return Long.parseLong(val.toString());
    }
}
