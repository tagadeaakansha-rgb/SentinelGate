package com.apilimit.service;

import com.apilimit.domain.entity.RequestLog;
import com.apilimit.domain.enums.RequestDecision;
import com.apilimit.ratelimit.BucketStateSnapshot;
import com.apilimit.ratelimit.TokenBucketEngine;
import com.apilimit.repository.ApiClientRepository;
import com.apilimit.repository.RateLimitRuleRepository;
import com.apilimit.repository.RequestLogRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

@Service
public class AnalyticsService {

    public record ClientViolationSummary(
        String clientId,
        long totalRequests,
        long allowedRequests,
        long blockedRequests,
        double blockRatePercent,
        Instant lastSeen
    ) {
    }

    public record EndpointMetric(
        String endpoint,
        long totalRequests,
        long allowedRequests,
        long blockedRequests,
        double blockRatePercent,
        double avgLatencyMs
    ) {
    }

    public record TimeBucketPoint(
        Instant timestamp,
        long allowed,
        long blockedRateLimit,
        long blockedConcurrency,
        double avgLatencyMs
    ) {
    }

    public record AnalyticsSummaryDto(
        long totalRequests,
        long allowedRequests,
        long blockedRateLimitRequests,
        long blockedConcurrencyRequests,
        long blockedSuspendedRequests,
        double blockRatePercent,
        double avgLatencyMs,
        long p95LatencyMs,
        long activeRulesCount,
        long registeredClientsCount,
        String activeEngine,
        List<ClientViolationSummary> topClients,
        List<EndpointMetric> endpointBreakdown,
        List<TimeBucketPoint> timeSeries
    ) {
    }

    private final RequestLogRepository requestLogRepository;
    private final RateLimitRuleRepository ruleRepository;
    private final ApiClientRepository clientRepository;
    private final RuleMatchingService ruleMatchingService;
    private final TokenBucketEngine tokenBucketEngine;

    public AnalyticsService(
        RequestLogRepository requestLogRepository,
        RateLimitRuleRepository ruleRepository,
        ApiClientRepository clientRepository,
        RuleMatchingService ruleMatchingService,
        TokenBucketEngine tokenBucketEngine
    ) {
        this.requestLogRepository = requestLogRepository;
        this.ruleRepository = ruleRepository;
        this.clientRepository = clientRepository;
        this.ruleMatchingService = ruleMatchingService;
        this.tokenBucketEngine = tokenBucketEngine;
    }

    public AnalyticsSummaryDto getSummary(int windowMinutes) {
        int clampedMinutes = Math.max(1, Math.min(windowMinutes, 1440));
        Instant since = Instant.now().minus(clampedMinutes, ChronoUnit.MINUTES);

        long total = requestLogRepository.countByCreatedAtAfter(since);
        long allowed = requestLogRepository.countByDecisionAndCreatedAtAfter(RequestDecision.ALLOWED, since);
        long blockedRate = requestLogRepository.countByDecisionAndCreatedAtAfter(RequestDecision.BLOCKED_RATE_LIMIT, since);
        long blockedConc = requestLogRepository.countByDecisionAndCreatedAtAfter(RequestDecision.BLOCKED_CONCURRENCY, since);
        long blockedSusp = requestLogRepository.countByDecisionAndCreatedAtAfter(RequestDecision.BLOCKED_SUSPENDED, since);
        long totalBlocked = blockedRate + blockedConc + blockedSusp;

        double blockRatePercent = total > 0 ? Math.round(((double) totalBlocked / total) * 10000.0) / 100.0 : 0.0;
        double avgLatency = Math.round(requestLogRepository.findAverageLatencySince(since) * 100.0) / 100.0;
        long p95Latency = computeP95(requestLogRepository.findSortedLatenciesSince(since));

        List<ClientViolationSummary> topClients = requestLogRepository
            .findTopClientsSummarySince(since, PageRequest.of(0, 6))
            .stream()
            .map(row -> {
                String cid = (String) row[0];
                long cTotal = ((Number) row[1]).longValue();
                long cAllowed = ((Number) row[2]).longValue();
                long cBlocked = ((Number) row[3]).longValue();
                Instant lastSeen = (Instant) row[4];
                double cBlockPct = cTotal > 0 ? Math.round(((double) cBlocked / cTotal) * 1000.0) / 10.0 : 0.0;
                return new ClientViolationSummary(cid, cTotal, cAllowed, cBlocked, cBlockPct, lastSeen);
            })
            .toList();

        List<EndpointMetric> endpoints = requestLogRepository
            .findEndpointBreakdownSince(since)
            .stream()
            .map(row -> {
                String ep = (String) row[0];
                long eTotal = ((Number) row[1]).longValue();
                long eAllowed = ((Number) row[2]).longValue();
                long eBlocked = ((Number) row[3]).longValue();
                double eLatency = Math.round(((Number) row[4]).doubleValue() * 100.0) / 100.0;
                double eBlockPct = eTotal > 0 ? Math.round(((double) eBlocked / eTotal) * 1000.0) / 10.0 : 0.0;
                return new EndpointMetric(ep, eTotal, eAllowed, eBlocked, eBlockPct, eLatency);
            })
            .toList();

        List<TimeBucketPoint> series = buildTimeSeries(since, clampedMinutes);

        long activeRules = ruleRepository.findByEnabledTrueOrderByPriorityAscIdAsc().size();
        long clientCount = clientRepository.count();

        return new AnalyticsSummaryDto(
            total,
            allowed,
            blockedRate,
            blockedConc,
            blockedSusp,
            blockRatePercent,
            avgLatency,
            p95Latency,
            activeRules,
            clientCount,
            tokenBucketEngine.getEngineName(),
            topClients,
            endpoints,
            series
        );
    }

    public BucketStateSnapshot inspectClientBucket(String clientId, String apiKey, String endpoint, String method) {
        RuleMatchingService.EffectivePolicy policy = ruleMatchingService.resolvePolicy(
            apiKey,
            clientId,
            "127.0.0.1",
            method,
            endpoint
        );
        return tokenBucketEngine.inspectState(
            policy.clientId(),
            policy.ruleKey(),
            policy.ruleName(),
            policy.capacity(),
            policy.refillRatePerSecond(),
            policy.maxConcurrent()
        );
    }

    private long computeP95(List<Long> sortedLatencies) {
        if (sortedLatencies.isEmpty()) {
            return 0L;
        }
        int idx = (int) Math.ceil(sortedLatencies.size() * 0.95) - 1;
        return sortedLatencies.get(Math.max(0, Math.min(idx, sortedLatencies.size() - 1)));
    }

    private List<TimeBucketPoint> buildTimeSeries(Instant since, int windowMinutes) {
        List<RequestLog> logs = requestLogRepository.findAllSinceOrderByCreatedAtAsc(since);
        int bucketCount = 24;
        long windowMs = windowMinutes * 60_000L;
        long bucketWidthMs = Math.max(1000L, windowMs / bucketCount);
        long startMs = since.toEpochMilli();

        Map<Integer, long[]> counts = new LinkedHashMap<>();
        for (int i = 0; i < bucketCount; i++) {
            counts.put(i, new long[5]); // allowed, blockedRate, blockedConc, latencySum, total
        }

        for (RequestLog log : logs) {
            int idx = (int) ((log.getCreatedAt().toEpochMilli() - startMs) / bucketWidthMs);
            if (idx < 0) idx = 0;
            if (idx >= bucketCount) idx = bucketCount - 1;
            long[] bucket = counts.get(idx);
            if (log.getDecision() == RequestDecision.ALLOWED) {
                bucket[0]++;
            } else if (log.getDecision() == RequestDecision.BLOCKED_CONCURRENCY) {
                bucket[2]++;
            } else {
                bucket[1]++;
            }
            bucket[3] += log.getLatencyMs();
            bucket[4]++;
        }

        List<TimeBucketPoint> points = new ArrayList<>(bucketCount);
        for (Map.Entry<Integer, long[]> entry : counts.entrySet()) {
            Instant ts = Instant.ofEpochMilli(startMs + (entry.getKey() * bucketWidthMs));
            long[] b = entry.getValue();
            double avgLat = b[4] > 0 ? Math.round(((double) b[3] / b[4]) * 100.0) / 100.0 : 0.0;
            points.add(new TimeBucketPoint(ts, b[0], b[1], b[2], avgLat));
        }
        return points;
    }
}
