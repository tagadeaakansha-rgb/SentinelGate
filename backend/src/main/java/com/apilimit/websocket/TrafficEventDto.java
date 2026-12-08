package com.apilimit.websocket;

import com.apilimit.domain.enums.RequestDecision;
import java.time.Instant;

/**
 * Real-time traffic event streamed over WebSocket (/topic/traffic) for every evaluated request.
 */
public record TrafficEventDto(
    String requestId,
    String clientId,
    String clientTier,
    String httpMethod,
    String endpoint,
    RequestDecision decision,
    int httpStatus,
    int tokensRemaining,
    int bucketCapacity,
    int activeConcurrent,
    int maxConcurrent,
    long latencyMs,
    String ruleName,
    String engineUsed,
    String reason,
    Instant timestamp
) {
}
