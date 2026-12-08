package com.apilimit.controller;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Protected downstream API gateway endpoints governed by RateLimitFilter.
 * Supports optional bounded delayMs parameter to demonstrate concurrent request enforcement.
 */
@RestController
@RequestMapping("/api/v1/gateway")
public class GatewayDemoController {

    @GetMapping("/orders")
    public Map<String, Object> getOrders(@RequestParam(defaultValue = "0") long delayMs) throws InterruptedException {
        simulateWork(delayMs, 15);
        return buildPayload("/api/v1/gateway/orders", "Fetched recent customer orders", Map.of("orderCount", 42, "region", "us-east-1"));
    }

    @PostMapping("/orders")
    public Map<String, Object> createOrder(@RequestParam(defaultValue = "0") long delayMs) throws InterruptedException {
        simulateWork(delayMs, 25);
        return buildPayload("/api/v1/gateway/orders", "Order accepted for fulfillment", Map.of("orderId", "ORD-" + UUID.randomUUID().toString().substring(0, 8)));
    }

    @RequestMapping(value = "/payments", method = {RequestMethod.GET, RequestMethod.POST})
    public Map<String, Object> processPayment(@RequestParam(defaultValue = "0") long delayMs) throws InterruptedException {
        simulateWork(delayMs, 35);
        return buildPayload("/api/v1/gateway/payments", "Payment authorization processed", Map.of("txId", "TXN-" + UUID.randomUUID().toString().substring(0, 8), "status", "AUTHORIZED"));
    }

    @GetMapping("/analytics")
    public Map<String, Object> getAnalytics(@RequestParam(defaultValue = "0") long delayMs) throws InterruptedException {
        simulateWork(delayMs, 50);
        return buildPayload("/api/v1/gateway/analytics", "Heavy analytical aggregation completed", Map.of("rowsScanned", 128400, "cacheHit", false));
    }

    @GetMapping("/users")
    public Map<String, Object> getUsers(@RequestParam(defaultValue = "0") long delayMs) throws InterruptedException {
        simulateWork(delayMs, 10);
        return buildPayload("/api/v1/gateway/users", "User directory slice returned", Map.of("activeUsers", 1840));
    }

    private void simulateWork(long requestedDelayMs, long defaultWorkMs) throws InterruptedException {
        long clamped = requestedDelayMs > 0 ? Math.min(requestedDelayMs, 2000L) : defaultWorkMs;
        if (clamped > 0) {
            Thread.sleep(clamped);
        }
    }

    private Map<String, Object> buildPayload(String endpoint, String message, Map<String, Object> data) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", "OK");
        body.put("endpoint", endpoint);
        body.put("message", message);
        body.put("data", data);
        body.put("processedAt", Instant.now().toString());
        return body;
    }
}
