package com.apilimit.service;

import com.apilimit.domain.entity.RateLimitRule;
import com.apilimit.domain.enums.ClientTier;
import com.apilimit.repository.RateLimitRuleRepository;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RuleManagementService {

    public record RuleRequest(
        @NotBlank String name,
        @NotBlank String endpointPattern,
        @NotBlank String httpMethod,
        ClientTier targetTier,
        @Min(1) int capacity,
        @DecimalMin("0.1") double refillRatePerSecond,
        @Min(1) int maxConcurrentRequests,
        Integer priority,
        Boolean enabled,
        Boolean tierScalingEnabled,
        String description
    ) {
    }

    private final RateLimitRuleRepository ruleRepository;
    private final RuleMatchingService ruleMatchingService;

    public RuleManagementService(RateLimitRuleRepository ruleRepository, RuleMatchingService ruleMatchingService) {
        this.ruleRepository = ruleRepository;
        this.ruleMatchingService = ruleMatchingService;
    }

    public List<RateLimitRule> listRules() {
        return ruleRepository.findAllByOrderByPriorityAscIdAsc();
    }

    @Transactional
    public RateLimitRule createRule(RuleRequest req) {
        if (ruleRepository.findByName(req.name().trim()).isPresent()) {
            throw new IllegalArgumentException("A rule with name '" + req.name() + "' already exists");
        }
        RateLimitRule rule = new RateLimitRule();
        applyRequest(rule, req);
        RateLimitRule saved = ruleRepository.save(rule);
        ruleMatchingService.invalidateRulesCache();
        return saved;
    }

    @Transactional
    public RateLimitRule updateRule(Long id, RuleRequest req) {
        RateLimitRule rule = ruleRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Rule not found: " + id));
        if (ruleRepository.existsByNameAndIdNot(req.name().trim(), id)) {
            throw new IllegalArgumentException("Another rule with name '" + req.name() + "' already exists");
        }
        applyRequest(rule, req);
        RateLimitRule saved = ruleRepository.save(rule);
        ruleMatchingService.invalidateRulesCache();
        return saved;
    }

    @Transactional
    public RateLimitRule toggleRule(Long id, boolean enabled) {
        RateLimitRule rule = ruleRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Rule not found: " + id));
        rule.setEnabled(enabled);
        RateLimitRule saved = ruleRepository.save(rule);
        ruleMatchingService.invalidateRulesCache();
        return saved;
    }

    @Transactional
    public void deleteRule(Long id) {
        if (!ruleRepository.existsById(id)) {
            throw new IllegalArgumentException("Rule not found: " + id);
        }
        ruleRepository.deleteById(id);
        ruleMatchingService.invalidateRulesCache();
    }

    private void applyRequest(RateLimitRule rule, RuleRequest req) {
        rule.setName(req.name().trim());
        rule.setEndpointPattern(req.endpointPattern().trim());
        rule.setHttpMethod(req.httpMethod().trim().toUpperCase());
        rule.setTargetTier(req.targetTier());
        rule.setCapacity(req.capacity());
        rule.setRefillRatePerSecond(req.refillRatePerSecond());
        rule.setMaxConcurrentRequests(req.maxConcurrentRequests());
        rule.setPriority(req.priority() != null ? req.priority() : 100);
        rule.setEnabled(req.enabled() == null || req.enabled());
        rule.setTierScalingEnabled(req.tierScalingEnabled() == null || req.tierScalingEnabled());
        rule.setDescription(req.description());
    }
}
