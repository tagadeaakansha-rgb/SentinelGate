package com.apilimit.ratelimit;

import static org.assertj.core.api.Assertions.assertThat;

import com.apilimit.domain.enums.RequestDecision;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class InMemoryTokenBucketEngineTest {

    private InMemoryTokenBucketEngine engine;

    @BeforeEach
    void setUp() {
        engine = new InMemoryTokenBucketEngine();
    }

    @Test
    void allowsBurstUpToCapacityThenBlocksAndRefillsOverTime() throws InterruptedException {
        for (int i = 0; i < 3; i++) {
            RateLimitDecision d = engine.evaluateAndAcquire("user-1", "rule-1", "Test Rule", 3, 10.0, 5);
            assertThat(d.allowed()).isTrue();
            assertThat(d.decision()).isEqualTo(RequestDecision.ALLOWED);
            assertThat(d.remainingTokens()).isEqualTo(2 - i);
            engine.releaseConcurrency("user-1");
        }

        RateLimitDecision blocked = engine.evaluateAndAcquire("user-1", "rule-1", "Test Rule", 3, 10.0, 5);
        assertThat(blocked.allowed()).isFalse();
        assertThat(blocked.decision()).isEqualTo(RequestDecision.BLOCKED_RATE_LIMIT);
        assertThat(blocked.retryAfterMs()).isGreaterThan(0);

        Thread.sleep(150);

        RateLimitDecision refilled = engine.evaluateAndAcquire("user-1", "rule-1", "Test Rule", 3, 10.0, 5);
        assertThat(refilled.allowed()).isTrue();
        engine.releaseConcurrency("user-1");
    }

    @Test
    void enforcesPerUserConcurrencyLimitAndReleasesProperly() {
        RateLimitDecision d1 = engine.evaluateAndAcquire("user-conc", "rule-1", "Conc Rule", 10, 5.0, 2);
        RateLimitDecision d2 = engine.evaluateAndAcquire("user-conc", "rule-1", "Conc Rule", 10, 5.0, 2);
        RateLimitDecision d3 = engine.evaluateAndAcquire("user-conc", "rule-1", "Conc Rule", 10, 5.0, 2);

        assertThat(d1.allowed()).isTrue();
        assertThat(d1.activeConcurrent()).isEqualTo(1);

        assertThat(d2.allowed()).isTrue();
        assertThat(d2.activeConcurrent()).isEqualTo(2);

        assertThat(d3.allowed()).isFalse();
        assertThat(d3.decision()).isEqualTo(RequestDecision.BLOCKED_CONCURRENCY);

        engine.releaseConcurrency("user-conc");
        RateLimitDecision d4 = engine.evaluateAndAcquire("user-conc", "rule-1", "Conc Rule", 10, 5.0, 2);
        assertThat(d4.allowed()).isTrue();
        assertThat(d4.activeConcurrent()).isEqualTo(2);

        engine.releaseConcurrency("user-conc");
        engine.releaseConcurrency("user-conc");
    }
}
