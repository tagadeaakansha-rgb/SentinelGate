package com.apilimit.controller;

import com.apilimit.ratelimit.BucketStateSnapshot;
import com.apilimit.service.AnalyticsService;
import com.apilimit.service.AnalyticsService.AnalyticsSummaryDto;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/summary")
    public AnalyticsSummaryDto getSummary(@RequestParam(defaultValue = "15") int windowMinutes) {
        return analyticsService.getSummary(windowMinutes);
    }

    @GetMapping("/bucket-state")
    public BucketStateSnapshot getBucketState(
        @RequestParam(required = false) String clientId,
        @RequestParam(required = false) String apiKey,
        @RequestParam(defaultValue = "/api/v1/gateway/orders") String endpoint,
        @RequestParam(defaultValue = "GET") String method
    ) {
        return analyticsService.inspectClientBucket(clientId, apiKey, endpoint, method);
    }
}
