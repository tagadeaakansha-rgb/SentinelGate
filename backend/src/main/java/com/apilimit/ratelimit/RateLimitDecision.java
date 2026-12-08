package com.apilimit.ratelimit;

import com.apilimit.domain.enums.RequestDecision;

/**
 * Immutable evaluation result produced by the rate-limiting engine.
 */
public record RateLimitDecision(
    boolean allowed,
    RequestDecision decision,
    int remainingTokens,
    int capacity,
    double refillRatePerSecond,
    int activeConcurrent,
    int maxConcurrent,
    long retryAfterMs,
    long resetAfterMs,
    String ruleName,
    String engineUsed,
    String reason
) {
}
