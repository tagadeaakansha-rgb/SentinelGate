package com.apilimit.ratelimit;

import com.apilimit.config.RateLimiterProperties;
import com.apilimit.domain.enums.RequestDecision;
import com.apilimit.service.RequestLoggingService;
import com.apilimit.service.RuleMatchingService;
import com.apilimit.service.RuleMatchingService.EffectivePolicy;
import com.apilimit.websocket.TelemetryPublisher;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Gateway HTTP filter enforcing Token Bucket rate limiting and per-user concurrent request caps
 * on protected API routes, publishing live WebSocket telemetry and MySQL audit logs.
 */
@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimiterProperties properties;
    private final RuleMatchingService ruleMatchingService;
    private final TokenBucketEngine tokenBucketEngine;
    private final RequestLoggingService loggingService;
    private final TelemetryPublisher telemetryPublisher;
    private final ObjectMapper objectMapper;

    public RateLimitFilter(
        RateLimiterProperties properties,
        RuleMatchingService ruleMatchingService,
        TokenBucketEngine tokenBucketEngine,
        RequestLoggingService loggingService,
        TelemetryPublisher telemetryPublisher,
        ObjectMapper objectMapper
    ) {
        this.properties = properties;
        this.ruleMatchingService = ruleMatchingService;
        this.tokenBucketEngine = tokenBucketEngine;
        this.loggingService = loggingService;
        this.telemetryPublisher = telemetryPublisher;
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }
        String uri = request.getRequestURI();
        return uri == null || !uri.startsWith(properties.getProtectedPathPrefix());
    }

    @Override
    protected void doFilterInternal(
        HttpServletRequest request,
        HttpServletResponse response,
        FilterChain filterChain
    ) throws ServletException, IOException {
        long startNanos = System.nanoTime();
        String requestId = "req-" + UUID.randomUUID().toString().substring(0, 12);
        String apiKey = request.getHeader("X-API-Key");
        String userId = request.getHeader("X-User-Id");
        String clientIp = extractClientIp(request);
        String method = request.getMethod();
        String path = request.getRequestURI();

        EffectivePolicy policy = ruleMatchingService.resolvePolicy(apiKey, userId, clientIp, method, path);

        if (!policy.clientActive()) {
            long latencyMs = elapsedMs(startNanos);
            RateLimitDecision suspendedDecision = new RateLimitDecision(
                false,
                RequestDecision.BLOCKED_SUSPENDED,
                0,
                policy.capacity(),
                policy.refillRatePerSecond(),
                0,
                policy.maxConcurrent(),
                60_000L,
                0L,
                policy.ruleName(),
                tokenBucketEngine.getEngineName(),
                "API client is suspended"
            );
            applyHeaders(response, requestId, policy, suspendedDecision);
            writeRejectionBody(response, HttpStatus.FORBIDDEN, requestId, policy.clientId(), suspendedDecision);
            loggingService.recordRequest(
                requestId, policy.clientId(), policy.tier().name(), clientIp, method, path,
                HttpStatus.FORBIDDEN.value(), latencyMs, suspendedDecision
            );
            return;
        }

        RateLimitDecision decision = tokenBucketEngine.evaluateAndAcquire(
            policy.clientId(),
            policy.ruleKey(),
            policy.ruleName(),
            policy.capacity(),
            policy.refillRatePerSecond(),
            policy.maxConcurrent()
        );

        applyHeaders(response, requestId, policy, decision);

        if (!decision.allowed()) {
            long latencyMs = elapsedMs(startNanos);
            writeRejectionBody(response, HttpStatus.TOO_MANY_REQUESTS, requestId, policy.clientId(), decision);
            loggingService.recordRequest(
                requestId, policy.clientId(), policy.tier().name(), clientIp, method, path,
                HttpStatus.TOO_MANY_REQUESTS.value(), latencyMs, decision
            );
            return;
        }

        telemetryPublisher.incrementInFlight();
        try {
            filterChain.doFilter(request, response);
        } finally {
            tokenBucketEngine.releaseConcurrency(policy.clientId());
            telemetryPublisher.decrementInFlight();
        }

        long latencyMs = elapsedMs(startNanos);
        int status = response.getStatus() > 0 ? response.getStatus() : HttpStatus.OK.value();
        loggingService.recordRequest(
            requestId, policy.clientId(), policy.tier().name(), clientIp, method, path,
            status, latencyMs, decision
        );
    }

    private void applyHeaders(
        HttpServletResponse response,
        String requestId,
        EffectivePolicy policy,
        RateLimitDecision decision
    ) {
        response.setHeader("X-Request-Id", requestId);
        response.setHeader("X-RateLimit-Limit", String.valueOf(decision.capacity()));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(decision.remainingTokens()));
        response.setHeader("X-RateLimit-Reset", String.valueOf(Math.max(0, (long) Math.ceil(decision.resetAfterMs() / 1000.0))));
        response.setHeader("X-RateLimit-Policy", policy.ruleName() + ";w=1;burst=" + decision.capacity());
        response.setHeader("X-Concurrent-Active", String.valueOf(decision.activeConcurrent()));
        response.setHeader("X-Concurrent-Limit", String.valueOf(decision.maxConcurrent()));

        if (!decision.allowed() && decision.retryAfterMs() > 0) {
            long retrySec = Math.max(1L, (long) Math.ceil(decision.retryAfterMs() / 1000.0));
            response.setHeader("Retry-After", String.valueOf(retrySec));
        }
    }

    private void writeRejectionBody(
        HttpServletResponse response,
        HttpStatus status,
        String requestId,
        String clientId,
        RateLimitDecision decision
    ) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", decision.decision().name());
        body.put("status", status.value());
        body.put("message", decision.reason());
        body.put("requestId", requestId);
        body.put("clientId", clientId);
        body.put("ruleName", decision.ruleName());
        body.put("remainingTokens", decision.remainingTokens());
        body.put("bucketCapacity", decision.capacity());
        body.put("activeConcurrent", decision.activeConcurrent());
        body.put("maxConcurrent", decision.maxConcurrent());
        body.put("retryAfterMs", decision.retryAfterMs());
        body.put("engine", decision.engineUsed());

        objectMapper.writeValue(response.getOutputStream(), body);
    }

    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr() != null ? request.getRemoteAddr() : "unknown";
    }

    private long elapsedMs(long startNanos) {
        return Math.max(1L, (System.nanoTime() - startNanos) / 1_000_000L);
    }
}
