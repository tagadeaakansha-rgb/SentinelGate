package com.apilimit.domain.enums;

/**
 * Outcome of evaluating an incoming API request against rate-limit and concurrency policies.
 */
public enum RequestDecision {
    ALLOWED,
    BLOCKED_RATE_LIMIT,
    BLOCKED_CONCURRENCY,
    BLOCKED_SUSPENDED;

    public boolean isAllowed() {
        return this == ALLOWED;
    }

    public boolean isBlocked() {
        return this != ALLOWED;
    }
}
