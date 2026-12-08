package com.apilimit.ratelimit;

import com.apilimit.domain.enums.RequestDecision;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;
import org.springframework.stereotype.Component;

/**
 * Thread-safe in-memory Token Bucket + per-user Concurrency Limiter.
 * Used in local dev/testing profiles and as a resilient circuit-breaker fallback if Redis is unreachable.
 */
@Component
public class InMemoryTokenBucketEngine implements TokenBucketEngine {

    private static final class BucketState {
        final ReentrantLock lock = new ReentrantLock();
        double tokens;
        long lastRefillNanos;
        int lastCapacity;

        BucketState(int capacity, long nowNanos) {
            this.tokens = capacity;
            this.lastRefillNanos = nowNanos;
            this.lastCapacity = capacity;
        }
    }

    private final ConcurrentHashMap<String, BucketState> buckets = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, AtomicInteger> concurrencyCounters = new ConcurrentHashMap<>();

    @Override
    public RateLimitDecision evaluateAndAcquire(
        String clientId,
        String ruleKey,
        String ruleName,
        int capacity,
        double refillRatePerSecond,
        int maxConcurrent
    ) {
        AtomicInteger concCounter = concurrencyCounters.computeIfAbsent(clientId, k -> new AtomicInteger(0));
        int acquiredCount = acquireConcurrencySlot(concCounter, maxConcurrent);
        if (acquiredCount < 0) {
            BucketStateSnapshot snap = inspectState(clientId, ruleKey, ruleName, capacity, refillRatePerSecond, maxConcurrent);
            return new RateLimitDecision(
                false,
                RequestDecision.BLOCKED_CONCURRENCY,
                (int) Math.floor(snap.availableTokens()),
                capacity,
                refillRatePerSecond,
                snap.activeConcurrent(),
                maxConcurrent,
                250L,
                0L,
                ruleName,
                getEngineName(),
                "Concurrent request limit exceeded (" + snap.activeConcurrent() + "/" + maxConcurrent + ")"
            );
        }

        String bucketMapKey = ruleKey + ":" + clientId;
        long nowNanos = System.nanoTime();
        BucketState bucket = buckets.computeIfAbsent(bucketMapKey, k -> new BucketState(capacity, nowNanos));

        bucket.lock.lock();
        try {
            refill(bucket, capacity, refillRatePerSecond, nowNanos);

            if (bucket.tokens >= 1.0) {
                bucket.tokens -= 1.0;
                int remaining = (int) Math.floor(bucket.tokens);
                long resetAfterMs = computeResetMs(bucket.tokens, capacity, refillRatePerSecond);
                return new RateLimitDecision(
                    true,
                    RequestDecision.ALLOWED,
                    remaining,
                    capacity,
                    refillRatePerSecond,
                    acquiredCount,
                    maxConcurrent,
                    0L,
                    resetAfterMs,
                    ruleName,
                    getEngineName(),
                    "Request permitted"
                );
            } else {
                releaseConcurrency(clientId);
                double deficit = 1.0 - bucket.tokens;
                long retryAfterMs = refillRatePerSecond > 0
                    ? (long) Math.ceil((deficit / refillRatePerSecond) * 1000.0)
                    : 1000L;
                long resetAfterMs = computeResetMs(bucket.tokens, capacity, refillRatePerSecond);
                return new RateLimitDecision(
                    false,
                    RequestDecision.BLOCKED_RATE_LIMIT,
                    0,
                    capacity,
                    refillRatePerSecond,
                    Math.max(0, concCounter.get()),
                    maxConcurrent,
                    retryAfterMs,
                    resetAfterMs,
                    ruleName,
                    getEngineName(),
                    "Token bucket exhausted (0/" + capacity + " tokens)"
                );
            }
        } finally {
            bucket.lock.unlock();
        }
    }

    @Override
    public void releaseConcurrency(String clientId) {
        AtomicInteger counter = concurrencyCounters.get(clientId);
        if (counter != null) {
            counter.updateAndGet(val -> Math.max(0, val - 1));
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
        String bucketMapKey = ruleKey + ":" + clientId;
        long nowNanos = System.nanoTime();
        BucketState bucket = buckets.get(bucketMapKey);
        double available = capacity;
        if (bucket != null) {
            bucket.lock.lock();
            try {
                refill(bucket, capacity, refillRatePerSecond, nowNanos);
                available = bucket.tokens;
            } finally {
                bucket.lock.unlock();
            }
        }
        int active = concurrencyCounters.getOrDefault(clientId, new AtomicInteger(0)).get();
        return new BucketStateSnapshot(
            clientId,
            ruleName,
            Math.round(available * 100.0) / 100.0,
            capacity,
            refillRatePerSecond,
            active,
            maxConcurrent,
            getEngineName()
        );
    }

    @Override
    public void resetClient(String clientId) {
        concurrencyCounters.remove(clientId);
        String suffix = ":" + clientId;
        for (Map.Entry<String, BucketState> entry : buckets.entrySet()) {
            if (entry.getKey().endsWith(suffix)) {
                buckets.remove(entry.getKey());
            }
        }
    }

    @Override
    public String getEngineName() {
        return "in-memory";
    }

    private int acquireConcurrencySlot(AtomicInteger counter, int maxConcurrent) {
        while (true) {
            int current = counter.get();
            if (current >= maxConcurrent) {
                return -1;
            }
            if (counter.compareAndSet(current, current + 1)) {
                return current + 1;
            }
        }
    }

    private void refill(BucketState bucket, int capacity, double refillRatePerSecond, long nowNanos) {
        if (bucket.lastCapacity != capacity) {
            bucket.tokens = Math.min(bucket.tokens, capacity);
            bucket.lastCapacity = capacity;
        }
        long elapsedNanos = Math.max(0L, nowNanos - bucket.lastRefillNanos);
        double added = (elapsedNanos / 1_000_000_000.0) * refillRatePerSecond;
        bucket.tokens = Math.min(capacity, bucket.tokens + added);
        bucket.lastRefillNanos = nowNanos;
    }

    private long computeResetMs(double remainingTokens, int capacity, double refillRatePerSecond) {
        if (refillRatePerSecond <= 0 || remainingTokens >= capacity) {
            return 0L;
        }
        return (long) Math.ceil(((capacity - remainingTokens) / refillRatePerSecond) * 1000.0);
    }
}
