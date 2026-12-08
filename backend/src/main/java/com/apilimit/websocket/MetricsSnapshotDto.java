package com.apilimit.websocket;

import java.time.Instant;

/**
 * Per-second aggregated telemetry snapshot broadcast on /topic/metrics.
 */
public record MetricsSnapshotDto(
    Instant timestamp,
    long allowedPerSecond,
    long blockedRateLimitPerSecond,
    long blockedConcurrencyPerSecond,
    long totalPerSecond,
    double averageLatencyMs,
    long activeInFlightRequests,
    String activeEngine
) {
}
