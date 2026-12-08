package com.apilimit.controller;

import com.apilimit.domain.entity.RateLimitRule;
import com.apilimit.service.RuleManagementService;
import com.apilimit.service.RuleManagementService.RuleRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/rules")
public class RuleController {

    private final RuleManagementService ruleService;

    public RuleController(RuleManagementService ruleService) {
        this.ruleService = ruleService;
    }

    @GetMapping
    public List<RateLimitRule> listRules() {
        return ruleService.listRules();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RateLimitRule createRule(@Valid @RequestBody RuleRequest request) {
        return ruleService.createRule(request);
    }

    @PutMapping("/{id}")
    public RateLimitRule updateRule(@PathVariable Long id, @Valid @RequestBody RuleRequest request) {
        return ruleService.updateRule(id, request);
    }

    @PatchMapping("/{id}/toggle")
    public RateLimitRule toggleRule(@PathVariable Long id, @RequestBody Map<String, Boolean> body) {
        boolean enabled = Boolean.TRUE.equals(body.get("enabled"));
        return ruleService.toggleRule(id, enabled);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteRule(@PathVariable Long id) {
        ruleService.deleteRule(id);
    }
}
