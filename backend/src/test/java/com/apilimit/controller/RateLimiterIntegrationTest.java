package com.apilimit.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.apilimit.repository.RequestLogRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class RateLimiterIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RequestLogRepository logRepository;

    @Test
    void enforcesTokenBucketHeadersAndBlocksWhenExhausted() throws Exception {
        long initialLogs = logRepository.count();

        // aggressive-scraper-99 has customCapacity = 5, refillRate = 1.0
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(get("/api/v1/gateway/orders")
                    .header("X-API-Key", "sk_live_bot_99"))
                .andExpect(status().isOk())
                .andExpect(header().exists("X-RateLimit-Limit"))
                .andExpect(header().exists("X-RateLimit-Remaining"));
        }

        // 6th rapid request should be rate limited with 429
        mockMvc.perform(get("/api/v1/gateway/orders")
                .header("X-API-Key", "sk_live_bot_99"))
            .andExpect(status().isTooManyRequests())
            .andExpect(header().exists("Retry-After"))
            .andExpect(jsonPath("$.error").value("BLOCKED_RATE_LIMIT"))
            .andExpect(jsonPath("$.clientId").value("aggressive-scraper-99"));

        // Wait briefly for @Async log persistence
        Thread.sleep(300);
        assertThat(logRepository.count()).isGreaterThanOrEqualTo(initialLogs + 6);
    }

    @Test
    void analyticsAndRulesEndpointsWorkCleanly() throws Exception {
        mockMvc.perform(get("/api/v1/analytics/summary?windowMinutes=60"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalRequests", greaterThanOrEqualTo(1)))
            .andExpect(jsonPath("$.activeEngine").value("in-memory"));

        mockMvc.perform(post("/api/v1/rules")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "name": "Test Custom Policy",
                      "endpointPattern": "/api/v1/gateway/custom/**",
                      "httpMethod": "GET",
                      "capacity": 30,
                      "refillRatePerSecond": 10.0,
                      "maxConcurrentRequests": 10,
                      "priority": 50,
                      "enabled": true,
                      "tierScalingEnabled": true
                    }
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.name").value("Test Custom Policy"));
    }
}
