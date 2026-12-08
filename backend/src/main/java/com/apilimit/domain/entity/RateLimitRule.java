package com.apilimit.domain.entity;

import com.apilimit.domain.enums.ClientTier;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/**
 * Configurable Token Bucket and Concurrency rule stored in MySQL.
 */
@Entity
@Table(
    name = "rate_limit_rules",
    uniqueConstraints = @UniqueConstraint(name = "uk_rule_name", columnNames = "name")
)
public class RateLimitRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(nullable = false, length = 100)
    private String name;

    @NotBlank
    @Column(name = "endpoint_pattern", nullable = false, length = 200)
    private String endpointPattern;

    @NotBlank
    @Column(name = "http_method", nullable = false, length = 16)
    private String httpMethod = "*";

    @Enumerated(EnumType.STRING)
    @Column(name = "target_tier", length = 20)
    private ClientTier targetTier;

    @Min(1)
    @Column(nullable = false)
    private int capacity;

    @DecimalMin("0.1")
    @Column(name = "refill_rate_per_second", nullable = false)
    private double refillRatePerSecond;

    @Min(1)
    @Column(name = "max_concurrent_requests", nullable = false)
    private int maxConcurrentRequests;

    @NotNull
    @Column(nullable = false)
    private Integer priority = 100;

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(name = "tier_scaling_enabled", nullable = false)
    private boolean tierScalingEnabled = true;

    @Column(length = 300)
    private String description;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEndpointPattern() {
        return endpointPattern;
    }

    public void setEndpointPattern(String endpointPattern) {
        this.endpointPattern = endpointPattern;
    }

    public String getHttpMethod() {
        return httpMethod;
    }

    public void setHttpMethod(String httpMethod) {
        this.httpMethod = httpMethod;
    }

    public ClientTier getTargetTier() {
        return targetTier;
    }

    public void setTargetTier(ClientTier targetTier) {
        this.targetTier = targetTier;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public double getRefillRatePerSecond() {
        return refillRatePerSecond;
    }

    public void setRefillRatePerSecond(double refillRatePerSecond) {
        this.refillRatePerSecond = refillRatePerSecond;
    }

    public int getMaxConcurrentRequests() {
        return maxConcurrentRequests;
    }

    public void setMaxConcurrentRequests(int maxConcurrentRequests) {
        this.maxConcurrentRequests = maxConcurrentRequests;
    }

    public Integer getPriority() {
        return priority;
    }

    public void setPriority(Integer priority) {
        this.priority = priority;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isTierScalingEnabled() {
        return tierScalingEnabled;
    }

    public void setTierScalingEnabled(boolean tierScalingEnabled) {
        this.tierScalingEnabled = tierScalingEnabled;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
