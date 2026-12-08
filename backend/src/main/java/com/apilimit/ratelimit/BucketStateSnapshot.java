package com.apilimit.ratelimit;

/**
 * Live state snapshot of a client's Token Bucket and concurrency counter.
 */
public record BucketStateSnapshot(
    String clientId,
    String ruleName,
    double availableTokens,
    int capacity,
    double refillRatePerSecond,
    int activeConcurrent,
    int maxConcurrent,
    String engineMode
) {
}
