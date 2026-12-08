package com.apilimit.websocket;

import com.apilimit.domain.enums.RequestDecision;
import com.apilimit.ratelimit.TokenBucketEngine;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Streams real-time per-request events and 1-second aggregated RPS/latency metrics over STOMP WebSocket.
 */
@Component
public class TelemetryPublisher {

    private final SimpMessagingTemplate messagingTemplate;
    private final TokenBucketEngine tokenBucketEngine;

    private final AtomicLong allowedWindow = new AtomicLong(0);
    private final AtomicLong blockedRateWindow = new AtomicLong(0);
    private final AtomicLong blockedConcWindow = new AtomicLong(0);
    private final AtomicLong latencySumWindow = new AtomicLong(0);
    private final AtomicLong countWindow = new AtomicLong(0);
    private final AtomicInteger inFlightRequests = new AtomicInteger(0);

    public TelemetryPublisher(SimpMessagingTemplate messagingTemplate, TokenBucketEngine tokenBucketEngine) {
        this.messagingTemplate = messagingTemplate;
        this.tokenBucketEngine = tokenBucketEngine;
    }

    public void incrementInFlight() {
        inFlightRequests.incrementAndGet();
    }

    public void decrementInFlight() {
        inFlightRequests.updateAndGet(v -> Math.max(0, v - 1));
    }

    public void publishTrafficEvent(TrafficEventDto event) {
        countWindow.incrementAndGet();
        latencySumWindow.addAndGet(event.latencyMs());

        if (event.decision() == RequestDecision.ALLOWED) {
            allowedWindow.incrementAndGet();
        } else if (event.decision() == RequestDecision.BLOCKED_CONCURRENCY) {
            blockedConcWindow.incrementAndGet();
        } else {
            blockedRateWindow.incrementAndGet();
        }

        messagingTemplate.convertAndSend("/topic/traffic", event);
    }

    @Scheduled(fixedRate = 1000)
    public void publishOneSecondSnapshot() {
        long allowed = allowedWindow.getAndSet(0);
        long blockedRate = blockedRateWindow.getAndSet(0);
        long blockedConc = blockedConcWindow.getAndSet(0);
        long total = countWindow.getAndSet(0);
        long latencySum = latencySumWindow.getAndSet(0);

        double avgLatency = total > 0 ? Math.round(((double) latencySum / total) * 100.0) / 100.0 : 0.0;

        MetricsSnapshotDto snapshot = new MetricsSnapshotDto(
            Instant.now(),
            allowed,
            blockedRate,
            blockedConc,
            total,
            avgLatency,
            inFlightRequests.get(),
            tokenBucketEngine.getEngineName()
        );

        messagingTemplate.convertAndSend("/topic/metrics", snapshot);
    }
}
