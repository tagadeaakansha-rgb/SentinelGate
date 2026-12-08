package com.apilimit.service;

import com.apilimit.domain.entity.RequestLog;
import com.apilimit.ratelimit.RateLimitDecision;
import com.apilimit.repository.RequestLogRepository;
import com.apilimit.websocket.TelemetryPublisher;
import com.apilimit.websocket.TrafficEventDto;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * Persists request decisions asynchronously to MySQL and immediately broadcasts live events over WebSocket.
 */
@Service
public class RequestLoggingService {

    private static final Logger log = LoggerFactory.getLogger(RequestLoggingService.class);

    private final RequestLogRepository requestLogRepository;
    private final TelemetryPublisher telemetryPublisher;

    public RequestLoggingService(RequestLogRepository requestLogRepository, TelemetryPublisher telemetryPublisher) {
        this.requestLogRepository = requestLogRepository;
        this.telemetryPublisher = telemetryPublisher;
    }

    public void recordRequest(
        String requestId,
        String clientId,
        String clientTier,
        String ipAddress,
        String httpMethod,
        String endpoint,
        int httpStatus,
        long latencyMs,
        RateLimitDecision decision
    ) {
        Instant now = Instant.now();

        TrafficEventDto event = new TrafficEventDto(
            requestId,
            clientId,
            clientTier,
            httpMethod,
            endpoint,
            decision.decision(),
            httpStatus,
            decision.remainingTokens(),
            decision.capacity(),
            decision.activeConcurrent(),
            decision.maxConcurrent(),
            latencyMs,
            decision.ruleName(),
            decision.engineUsed(),
            decision.reason(),
            now
        );

        telemetryPublisher.publishTrafficEvent(event);
        persistAsync(requestId, clientId, clientTier, ipAddress, httpMethod, endpoint, httpStatus, latencyMs, decision, now);
    }

    @Async("requestLogExecutor")
    public void persistAsync(
        String requestId,
        String clientId,
        String clientTier,
        String ipAddress,
        String httpMethod,
        String endpoint,
        int httpStatus,
        long latencyMs,
        RateLimitDecision decision,
        Instant timestamp
    ) {
        try {
            RequestLog entry = new RequestLog();
            entry.setRequestId(requestId);
            entry.setClientId(clientId);
            entry.setClientTier(clientTier);
            entry.setIpAddress(ipAddress);
            entry.setHttpMethod(httpMethod);
            entry.setEndpoint(endpoint);
            entry.setDecision(decision.decision());
            entry.setHttpStatus(httpStatus);
            entry.setTokensRemaining(decision.remainingTokens());
            entry.setBucketCapacity(decision.capacity());
            entry.setActiveConcurrent(decision.activeConcurrent());
            entry.setMaxConcurrent(decision.maxConcurrent());
            entry.setLatencyMs(latencyMs);
            entry.setRuleName(decision.ruleName());
            entry.setReason(decision.reason());
            entry.setCreatedAt(timestamp);

            requestLogRepository.save(entry);
        } catch (Exception ex) {
            log.error("Failed to persist request log {}: {}", requestId, ex.getMessage());
        }
    }
}
