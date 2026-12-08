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
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/**
 * Registered API consumer with tier assignment and optional per-user quota overrides.
 */
@Entity
@Table(
    name = "api_clients",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_client_id", columnNames = "client_id"),
        @UniqueConstraint(name = "uk_api_key", columnNames = "api_key")
    }
)
public class ApiClient {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(name = "client_id", nullable = false, length = 80)
    private String clientId;

    @NotBlank
    @Column(name = "display_name", nullable = false, length = 120)
    private String displayName;

    @NotBlank
    @Column(name = "api_key", nullable = false, length = 120)
    private String apiKey;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ClientTier tier = ClientTier.FREE;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "custom_capacity")
    private Integer customCapacity;

    @Column(name = "custom_refill_rate")
    private Double customRefillRate;

    @Column(name = "custom_max_concurrent")
    private Integer customMaxConcurrent;

    @Column(length = 250)
    private String notes;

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

    public String getClientId() {
        return clientId;
    }

    public void setClientId(String clientId) {
        this.clientId = clientId;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public ClientTier getTier() {
        return tier;
    }

    public void setTier(ClientTier tier) {
        this.tier = tier;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public Integer getCustomCapacity() {
        return customCapacity;
    }

    public void setCustomCapacity(Integer customCapacity) {
        this.customCapacity = customCapacity;
    }

    public Double getCustomRefillRate() {
        return customRefillRate;
    }

    public void setCustomRefillRate(Double customRefillRate) {
        this.customRefillRate = customRefillRate;
    }

    public Integer getCustomMaxConcurrent() {
        return customMaxConcurrent;
    }

    public void setCustomMaxConcurrent(Integer customMaxConcurrent) {
        this.customMaxConcurrent = customMaxConcurrent;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
