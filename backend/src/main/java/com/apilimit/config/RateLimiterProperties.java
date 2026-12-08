package com.apilimit.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Strongly typed configuration properties for the API rate limiter engine and defaults.
 */
@ConfigurationProperties(prefix = "app.rate-limiter")
public class RateLimiterProperties {

    private String engine = "redis";
    private boolean fallbackToInMemory = true;
    private long bucketTtlSeconds = 3600;
    private long concurrencyLeaseSeconds = 30;
    private String protectedPathPrefix = "/api/v1/gateway";
    private int defaultCapacity = 20;
    private double defaultRefillRate = 5.0;
    private int defaultMaxConcurrent = 8;
    private boolean seedDemoData = true;

    public String getEngine() {
        return engine;
    }

    public void setEngine(String engine) {
        this.engine = engine;
    }

    public boolean isFallbackToInMemory() {
        return fallbackToInMemory;
    }

    public void setFallbackToInMemory(boolean fallbackToInMemory) {
        this.fallbackToInMemory = fallbackToInMemory;
    }

    public long getBucketTtlSeconds() {
        return bucketTtlSeconds;
    }

    public void setBucketTtlSeconds(long bucketTtlSeconds) {
        this.bucketTtlSeconds = bucketTtlSeconds;
    }

    public long getConcurrencyLeaseSeconds() {
        return concurrencyLeaseSeconds;
    }

    public void setConcurrencyLeaseSeconds(long concurrencyLeaseSeconds) {
        this.concurrencyLeaseSeconds = concurrencyLeaseSeconds;
    }

    public String getProtectedPathPrefix() {
        return protectedPathPrefix;
    }

    public void setProtectedPathPrefix(String protectedPathPrefix) {
        this.protectedPathPrefix = protectedPathPrefix;
    }

    public int getDefaultCapacity() {
        return defaultCapacity;
    }

    public void setDefaultCapacity(int defaultCapacity) {
        this.defaultCapacity = defaultCapacity;
    }

    public double getDefaultRefillRate() {
        return defaultRefillRate;
    }

    public void setDefaultRefillRate(double defaultRefillRate) {
        this.defaultRefillRate = defaultRefillRate;
    }

    public int getDefaultMaxConcurrent() {
        return defaultMaxConcurrent;
    }

    public void setDefaultMaxConcurrent(int defaultMaxConcurrent) {
        this.defaultMaxConcurrent = defaultMaxConcurrent;
    }

    public boolean isSeedDemoData() {
        return seedDemoData;
    }

    public void setSeedDemoData(boolean seedDemoData) {
        this.seedDemoData = seedDemoData;
    }
}
