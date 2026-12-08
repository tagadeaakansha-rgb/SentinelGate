package com.apilimit.service;

import com.apilimit.config.RateLimiterProperties;
import com.apilimit.domain.entity.ApiClient;
import com.apilimit.domain.entity.RateLimitRule;
import com.apilimit.domain.enums.ClientTier;
import com.apilimit.repository.ApiClientRepository;
import com.apilimit.repository.RateLimitRuleRepository;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;
import org.springframework.util.AntPathMatcher;

/**
 * Resolves the effective Token Bucket & concurrency parameters for an incoming request
 * by matching MySQL-backed rules and registered API clients with fast in-memory caching.
 */
@Service
public class RuleMatchingService {

    public record EffectivePolicy(
        String clientId,
        ClientTier tier,
        boolean clientActive,
        String ruleKey,
        String ruleName,
        int capacity,
        double refillRatePerSecond,
        int maxConcurrent
    ) {
    }

    private final RateLimitRuleRepository ruleRepository;
    private final ApiClientRepository clientRepository;
    private final RateLimiterProperties properties;
    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    private volatile List<RateLimitRule> cachedRules;
    private final Map<String, Optional<ApiClient>> clientByKeyCache = new ConcurrentHashMap<>();
    private final Map<String, Optional<ApiClient>> clientByIdCache = new ConcurrentHashMap<>();

    public RuleMatchingService(
        RateLimitRuleRepository ruleRepository,
        ApiClientRepository clientRepository,
        RateLimiterProperties properties
    ) {
        this.ruleRepository = ruleRepository;
        this.clientRepository = clientRepository;
        this.properties = properties;
    }

    public EffectivePolicy resolvePolicy(String rawApiKey, String rawUserId, String fallbackIp, String method, String path) {
        ApiClient client = resolveClient(rawApiKey, rawUserId);
        String resolvedClientId = client != null
            ? client.getClientId()
            : (hasText(rawUserId) ? rawUserId.trim() : "ip-" + fallbackIp);

        ClientTier tier = client != null ? client.getTier() : ClientTier.FREE;
        boolean active = client == null || client.isActive();

        RateLimitRule matchedRule = findMatchingRule(method, path, tier);

        String ruleKey = matchedRule != null ? "rule-" + matchedRule.getId() : "default";
        String ruleName = matchedRule != null ? matchedRule.getName() : "Global Default";

        int baseCapacity = matchedRule != null ? matchedRule.getCapacity() : properties.getDefaultCapacity();
        double baseRefill = matchedRule != null ? matchedRule.getRefillRatePerSecond() : properties.getDefaultRefillRate();
        int baseConc = matchedRule != null ? matchedRule.getMaxConcurrentRequests() : properties.getDefaultMaxConcurrent();

        boolean scaleByTier = matchedRule == null || (matchedRule.isTierScalingEnabled() && matchedRule.getTargetTier() == null);
        double multiplier = scaleByTier ? tier.getMultiplier() : 1.0;

        int effectiveCapacity = (int) Math.max(1, Math.round(baseCapacity * multiplier));
        double effectiveRefill = Math.max(0.1, Math.round(baseRefill * multiplier * 100.0) / 100.0);
        int effectiveConc = (int) Math.max(1, Math.round(baseConc * (scaleByTier ? Math.max(1.0, multiplier * 0.75) : 1.0)));

        if (client != null) {
            if (client.getCustomCapacity() != null) {
                effectiveCapacity = client.getCustomCapacity();
            }
            if (client.getCustomRefillRate() != null) {
                effectiveRefill = client.getCustomRefillRate();
            }
            if (client.getCustomMaxConcurrent() != null) {
                effectiveConc = client.getCustomMaxConcurrent();
            }
        }

        return new EffectivePolicy(
            resolvedClientId,
            tier,
            active,
            ruleKey,
            ruleName,
            effectiveCapacity,
            effectiveRefill,
            effectiveConc
        );
    }

    public void invalidateRulesCache() {
        this.cachedRules = null;
    }

    public void invalidateClientCache() {
        this.clientByKeyCache.clear();
        this.clientByIdCache.clear();
    }

    private ApiClient resolveClient(String rawApiKey, String rawUserId) {
        if (hasText(rawApiKey)) {
            Optional<ApiClient> byKey = clientByKeyCache.computeIfAbsent(
                rawApiKey.trim(),
                clientRepository::findByApiKey
            );
            if (byKey.isPresent()) {
                return byKey.get();
            }
        }
        if (hasText(rawUserId)) {
            Optional<ApiClient> byId = clientByIdCache.computeIfAbsent(
                rawUserId.trim(),
                clientRepository::findByClientId
            );
            if (byId.isPresent()) {
                return byId.get();
            }
        }
        return null;
    }

    private RateLimitRule findMatchingRule(String method, String path, ClientTier tier) {
        List<RateLimitRule> rules = getActiveRules();
        for (RateLimitRule rule : rules) {
            if (rule.getTargetTier() != null && rule.getTargetTier() != tier) {
                continue;
            }
            String ruleMethod = rule.getHttpMethod();
            if (!"*".equals(ruleMethod) && !ruleMethod.equalsIgnoreCase(method)) {
                continue;
            }
            if (pathMatcher.match(rule.getEndpointPattern(), path)) {
                return rule;
            }
        }
        return null;
    }

    private List<RateLimitRule> getActiveRules() {
        List<RateLimitRule> current = this.cachedRules;
        if (current == null) {
            current = ruleRepository.findByEnabledTrueOrderByPriorityAscIdAsc();
            this.cachedRules = current;
        }
        return current;
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
