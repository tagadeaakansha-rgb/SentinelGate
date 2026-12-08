package com.apilimit.domain.entity;

import com.apilimit.domain.enums.RequestDecision;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * Persistent MySQL audit log for every incoming API request evaluated by the rate limiter.
 */
@Entity
@Table(
    name = "request_logs",
    indexes = {
        @Index(name = "idx_logs_created_at", columnList = "created_at"),
        @Index(name = "idx_logs_client_created", columnList = "client_id, created_at"),
        @Index(name = "idx_logs_decision_created", columnList = "decision, created_at"),
        @Index(name = "idx_logs_endpoint", columnList = "endpoint")
    }
)
public class RequestLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "request_id", nullable = false, length = 64)
    private String requestId;

    @Column(name = "client_id", nullable = false, length = 80)
    private String clientId;

    @Column(name = "client_tier", length = 20)
    private String clientTier;

    @Column(name = "ip_address", length = 64)
    private String ipAddress;

    @Column(name = "http_method", nullable = false, length = 12)
    private String httpMethod;

    @Column(nullable = false, length = 255)
    private String endpoint;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private RequestDecision decision;

    @Column(name = "http_status", nullable = false)
    private int httpStatus;

    @Column(name = "tokens_remaining", nullable = false)
    private int tokensRemaining;

    @Column(name = "bucket_capacity", nullable = false)
    private int bucketCapacity;

    @Column(name = "active_concurrent", nullable = false)
    private int activeConcurrent;

    @Column(name = "max_concurrent", nullable = false)
    private int maxConcurrent;

    @Column(name = "latency_ms", nullable = false)
    private long latencyMs;

    @Column(name = "rule_name", length = 100)
    private String ruleName;

    @Column(length = 255)
    private String reason;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getRequestId() {
        return requestId;
    }

    public void setRequestId(String requestId) {
        this.requestId = requestId;
    }

    public String getClientId() {
        return clientId;
    }

    public void setClientId(String clientId) {
        this.clientId = clientId;
    }

    public String getClientTier() {
        return clientTier;
    }

    public void setClientTier(String clientTier) {
        this.clientTier = clientTier;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public void setIpAddress(String ipAddress) {
        this.ipAddress = ipAddress;
    }

    public String getHttpMethod() {
        return httpMethod;
    }

    public void setHttpMethod(String httpMethod) {
        this.httpMethod = httpMethod;
    }

    public String getEndpoint() {
        return endpoint;
    }

    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
    }

    public RequestDecision getDecision() {
        return decision;
    }

    public void setDecision(RequestDecision decision) {
        this.decision = decision;
    }

    public int getHttpStatus() {
        return httpStatus;
    }

    public void setHttpStatus(int httpStatus) {
        this.httpStatus = httpStatus;
    }

    public int getTokensRemaining() {
        return tokensRemaining;
    }

    public void setTokensRemaining(int tokensRemaining) {
        this.tokensRemaining = tokensRemaining;
    }

    public int getBucketCapacity() {
        return bucketCapacity;
    }

    public void setBucketCapacity(int bucketCapacity) {
        this.bucketCapacity = bucketCapacity;
    }

    public int getActiveConcurrent() {
        return activeConcurrent;
    }

    public void setActiveConcurrent(int activeConcurrent) {
        this.activeConcurrent = activeConcurrent;
    }

    public int getMaxConcurrent() {
        return maxConcurrent;
    }

    public void setMaxConcurrent(int maxConcurrent) {
        this.maxConcurrent = maxConcurrent;
    }

    public long getLatencyMs() {
        return latencyMs;
    }

    public void setLatencyMs(long latencyMs) {
        this.latencyMs = latencyMs;
    }

    public String getRuleName() {
        return ruleName;
    }

    public void setRuleName(String ruleName) {
        this.ruleName = ruleName;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
