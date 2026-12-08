package com.apilimit.domain.enums;

/**
 * Subscription tiers used for rate-limit policy selection and client quota scaling.
 */
public enum ClientTier {
    FREE(1.0),
    PRO(2.5),
    ENTERPRISE(5.0);

    private final double multiplier;

    ClientTier(double multiplier) {
        this.multiplier = multiplier;
    }

    /**
     * Returns the capacity/refill multiplier applied to base endpoint rules when tier scaling is enabled.
     */
    public double getMultiplier() {
        return multiplier;
    }
}
