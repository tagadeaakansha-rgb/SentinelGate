package com.apilimit.config;

import com.apilimit.domain.entity.ApiClient;
import com.apilimit.domain.entity.RateLimitRule;
import com.apilimit.domain.entity.RequestLog;
import com.apilimit.domain.enums.ClientTier;
import com.apilimit.domain.enums.RequestDecision;
import com.apilimit.repository.ApiClientRepository;
import com.apilimit.repository.RateLimitRuleRepository;
import com.apilimit.repository.RequestLogRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Seeds default Token Bucket policies, API clients, and realistic initial traffic logs when database is empty.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final RateLimitRuleRepository ruleRepository;
    private final ApiClientRepository clientRepository;
    private final RequestLogRepository logRepository;
    private final RateLimiterProperties properties;

    public DataSeeder(
        RateLimitRuleRepository ruleRepository,
        ApiClientRepository clientRepository,
        RequestLogRepository logRepository,
        RateLimiterProperties properties
    ) {
        this.ruleRepository = ruleRepository;
        this.clientRepository = clientRepository;
        this.logRepository = logRepository;
        this.properties = properties;
    }

    @Override
    public void run(String... args) {
        if (!properties.isSeedDemoData()) {
            return;
        }

        if (ruleRepository.count() == 0) {
            seedRules();
        }
        if (clientRepository.count() == 0) {
            seedClients();
        }
        if (logRepository.count() == 0) {
            seedInitialLogs();
        }
    }

    private void seedRules() {
        List<RateLimitRule> rules = new ArrayList<>();

        RateLimitRule payments = new RateLimitRule();
        payments.setName("Payments Strict Guard");
        payments.setEndpointPattern("/api/v1/gateway/payments/**");
        payments.setHttpMethod("*");
        payments.setCapacity(8);
        payments.setRefillRatePerSecond(2.0);
        payments.setMaxConcurrentRequests(3);
        payments.setPriority(10);
        payments.setTierScalingEnabled(true);
        payments.setDescription("Strict Token Bucket & low concurrency cap protecting checkout & payment processing.");
        rules.add(payments);

        RateLimitRule orders = new RateLimitRule();
        orders.setName("Orders API Standard");
        orders.setEndpointPattern("/api/v1/gateway/orders/**");
        orders.setHttpMethod("*");
        orders.setCapacity(15);
        orders.setRefillRatePerSecond(4.0);
        orders.setMaxConcurrentRequests(6);
        orders.setPriority(20);
        orders.setTierScalingEnabled(true);
        orders.setDescription("Balanced burst allowance for order creation and status lookups.");
        rules.add(orders);

        RateLimitRule analytics = new RateLimitRule();
        analytics.setName("Heavy Analytics Query Cap");
        analytics.setEndpointPattern("/api/v1/gateway/analytics/**");
        analytics.setHttpMethod("GET");
        analytics.setCapacity(10);
        analytics.setRefillRatePerSecond(2.5);
        analytics.setMaxConcurrentRequests(2);
        analytics.setPriority(30);
        analytics.setTierScalingEnabled(true);
        analytics.setDescription("Protects downstream read replicas from concurrent heavy report queries.");
        rules.add(analytics);

        RateLimitRule catchAll = new RateLimitRule();
        catchAll.setName("Gateway Default Fallback");
        catchAll.setEndpointPattern("/api/v1/gateway/**");
        catchAll.setHttpMethod("*");
        catchAll.setCapacity(20);
        catchAll.setRefillRatePerSecond(5.0);
        catchAll.setMaxConcurrentRequests(8);
        catchAll.setPriority(100);
        catchAll.setTierScalingEnabled(true);
        catchAll.setDescription("Catch-all rate-limit policy for all gateway routes.");
        rules.add(catchAll);

        ruleRepository.saveAll(rules);
        log.info("Seeded {} default rate-limit rules", rules.size());
    }

    private void seedClients() {
        List<ApiClient> clients = List.of(
            buildClient("acme-mobile-app", "Acme Mobile iOS", "sk_live_acme_free_01", ClientTier.FREE, true, null, null, null, "Consumer mobile client on Free tier"),
            buildClient("fintech-partner-pro", "FinTech Partner API", "sk_live_fintech_pro_02", ClientTier.PRO, true, null, null, null, "B2B webhook integration (2.5x multiplier)"),
            buildClient("global-checkout-ent", "Global Checkout Core", "sk_live_global_ent_03", ClientTier.ENTERPRISE, true, 60, 15.0, 20, "Enterprise SLA with dedicated custom capacity"),
            buildClient("aggressive-scraper-99", "Unverified Bot Client", "sk_live_bot_99", ClientTier.FREE, true, 5, 1.0, 2, "Throttled suspicious crawler with tight bucket")
        );
        clientRepository.saveAll(clients);
        log.info("Seeded {} demo API clients", clients.size());
    }

    private ApiClient buildClient(
        String clientId,
        String displayName,
        String apiKey,
        ClientTier tier,
        boolean active,
        Integer cap,
        Double refill,
        Integer conc,
        String notes
    ) {
        ApiClient c = new ApiClient();
        c.setClientId(clientId);
        c.setDisplayName(displayName);
        c.setApiKey(apiKey);
        c.setTier(tier);
        c.setActive(active);
        c.setCustomCapacity(cap);
        c.setCustomRefillRate(refill);
        c.setCustomMaxConcurrent(conc);
        c.setNotes(notes);
        return c;
    }

    private void seedInitialLogs() {
        Random rnd = new Random(42);
        Instant now = Instant.now();
        String[] endpoints = {
            "/api/v1/gateway/orders",
            "/api/v1/gateway/payments",
            "/api/v1/gateway/analytics",
            "/api/v1/gateway/users"
        };
        String[] methods = {"GET", "POST", "GET", "GET"};
        String[] rules = {"Orders API Standard", "Payments Strict Guard", "Heavy Analytics Query Cap", "Gateway Default Fallback"};
        String[] clients = {"acme-mobile-app", "fintech-partner-pro", "global-checkout-ent", "aggressive-scraper-99"};
        String[] tiers = {"FREE", "PRO", "ENTERPRISE", "FREE"};

        List<RequestLog> batch = new ArrayList<>();
        for (int i = 0; i < 120; i++) {
            int cIdx = i % 5 == 0 ? 3 : rnd.nextInt(clients.length);
            int eIdx = rnd.nextInt(endpoints.length);

            RequestDecision decision = RequestDecision.ALLOWED;
            int httpStatus = 200;
            String reason = "Request permitted";
            int remaining = 3 + rnd.nextInt(12);
            int conc = 1 + rnd.nextInt(3);

            if (cIdx == 3 && rnd.nextDouble() < 0.55) {
                decision = rnd.nextBoolean() ? RequestDecision.BLOCKED_RATE_LIMIT : RequestDecision.BLOCKED_CONCURRENCY;
                httpStatus = 429;
                reason = decision == RequestDecision.BLOCKED_RATE_LIMIT
                    ? "Token bucket exhausted (0/5 tokens)"
                    : "Concurrent request limit exceeded (2/2)";
                remaining = 0;
                conc = 2;
            } else if (eIdx == 1 && rnd.nextDouble() < 0.18) {
                decision = RequestDecision.BLOCKED_RATE_LIMIT;
                httpStatus = 429;
                reason = "Token bucket exhausted (0/8 tokens)";
                remaining = 0;
            }

            RequestLog entry = new RequestLog();
            entry.setRequestId("req-seed-" + String.format("%04d", i));
            entry.setClientId(clients[cIdx]);
            entry.setClientTier(tiers[cIdx]);
            entry.setIpAddress("10.24." + (1 + rnd.nextInt(10)) + "." + (10 + rnd.nextInt(200)));
            entry.setHttpMethod(methods[eIdx]);
            entry.setEndpoint(endpoints[eIdx]);
            entry.setDecision(decision);
            entry.setHttpStatus(httpStatus);
            entry.setTokensRemaining(remaining);
            entry.setBucketCapacity(cIdx == 3 ? 5 : 15);
            entry.setActiveConcurrent(conc);
            entry.setMaxConcurrent(cIdx == 3 ? 2 : 6);
            entry.setLatencyMs(decision.isAllowed() ? 8 + rnd.nextInt(45) : 1 + rnd.nextInt(4));
            entry.setRuleName(rules[eIdx]);
            entry.setReason(reason);
            entry.setCreatedAt(now.minus(120 - i, ChronoUnit.SECONDS).minusMillis(rnd.nextInt(900)));
            batch.add(entry);
        }

        logRepository.saveAll(batch);
        log.info("Seeded {} initial telemetry request logs", batch.size());
    }
}
