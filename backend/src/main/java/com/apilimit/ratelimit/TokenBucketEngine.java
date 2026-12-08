package com.apilimit.ratelimit;

/**
 * Abstraction for atomic Token Bucket rate limiting and per-user concurrency control.
 */
public interface TokenBucketEngine {

    /**
     * Attempts to acquire one concurrency slot and consume one token from the client's bucket.
     * Caller MUST invoke {@link #releaseConcurrency(String)} in a finally block if {@code allowed} is true
     * (internally handles releasing if concurrency was acquired but token bucket rejected).
     */
    RateLimitDecision evaluateAndAcquire(
        String clientId,
        String ruleKey,
        String ruleName,
        int capacity,
        double refillRatePerSecond,
        int maxConcurrent
    );

    /**
     * Releases one concurrency slot held by the client upon request completion.
     */
    void releaseConcurrency(String clientId);

    /**
     * Inspects current bucket & concurrency state without consuming tokens.
     */
    BucketStateSnapshot inspectState(
        String clientId,
        String ruleKey,
        String ruleName,
        int capacity,
        double refillRatePerSecond,
        int maxConcurrent
    );

    /**
     * Resets all rate-limit & concurrency state for a given client (e.g. admin override).
     */
    void resetClient(String clientId);

    /**
     * Reports the active engine name (e.g. "redis-lua" or "in-memory").
     */
    String getEngineName();
}
