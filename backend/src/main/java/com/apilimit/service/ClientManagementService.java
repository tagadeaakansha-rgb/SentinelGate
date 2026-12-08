package com.apilimit.service;

import com.apilimit.domain.entity.ApiClient;
import com.apilimit.domain.enums.ClientTier;
import com.apilimit.ratelimit.TokenBucketEngine;
import com.apilimit.repository.ApiClientRepository;
import com.apilimit.repository.RequestLogRepository;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClientManagementService {

    public record ClientCreateRequest(
        @NotBlank String clientId,
        @NotBlank String displayName,
        String apiKey,
        @NotNull ClientTier tier,
        Boolean active,
        Integer customCapacity,
        Double customRefillRate,
        Integer customMaxConcurrent,
        String notes
    ) {
    }

    public record ClientSummaryDto(
        Long id,
        String clientId,
        String displayName,
        String apiKey,
        ClientTier tier,
        boolean active,
        Integer customCapacity,
        Double customRefillRate,
        Integer customMaxConcurrent,
        String notes,
        long totalRequests,
        long blockedRequests,
        Instant createdAt
    ) {
    }

    private final ApiClientRepository clientRepository;
    private final RequestLogRepository requestLogRepository;
    private final RuleMatchingService ruleMatchingService;
    private final TokenBucketEngine tokenBucketEngine;

    public ClientManagementService(
        ApiClientRepository clientRepository,
        RequestLogRepository requestLogRepository,
        RuleMatchingService ruleMatchingService,
        TokenBucketEngine tokenBucketEngine
    ) {
        this.clientRepository = clientRepository;
        this.requestLogRepository = requestLogRepository;
        this.ruleMatchingService = ruleMatchingService;
        this.tokenBucketEngine = tokenBucketEngine;
    }

    public List<ClientSummaryDto> listClients() {
        Map<String, long[]> statsMap = new HashMap<>();
        for (Object[] row : requestLogRepository.findLifetimeClientStats()) {
            String cid = (String) row[0];
            long total = ((Number) row[1]).longValue();
            long blocked = ((Number) row[2]).longValue();
            statsMap.put(cid, new long[]{total, blocked});
        }

        return clientRepository.findAllByOrderByCreatedAtDesc().stream()
            .map(c -> {
                long[] s = statsMap.getOrDefault(c.getClientId(), new long[]{0L, 0L});
                return toDto(c, s[0], s[1]);
            })
            .toList();
    }

    @Transactional
    public ClientSummaryDto createClient(ClientCreateRequest req) {
        String cleanId = req.clientId().trim();
        if (clientRepository.existsByClientId(cleanId)) {
            throw new IllegalArgumentException("Client ID already exists: " + cleanId);
        }
        String key = (req.apiKey() != null && !req.apiKey().isBlank())
            ? req.apiKey().trim()
            : "sk_live_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);

        if (clientRepository.existsByApiKey(key)) {
            throw new IllegalArgumentException("API Key already exists");
        }

        ApiClient client = new ApiClient();
        client.setClientId(cleanId);
        client.setDisplayName(req.displayName().trim());
        client.setApiKey(key);
        client.setTier(req.tier());
        client.setActive(req.active() == null || req.active());
        client.setCustomCapacity(req.customCapacity());
        client.setCustomRefillRate(req.customRefillRate());
        client.setCustomMaxConcurrent(req.customMaxConcurrent());
        client.setNotes(req.notes());

        ApiClient saved = clientRepository.save(client);
        ruleMatchingService.invalidateClientCache();
        return toDto(saved, 0L, 0L);
    }

    @Transactional
    public ClientSummaryDto updateClient(Long id, ClientCreateRequest req) {
        ApiClient client = clientRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Client not found: " + id));
        client.setDisplayName(req.displayName().trim());
        client.setTier(req.tier());
        if (req.active() != null) {
            client.setActive(req.active());
        }
        client.setCustomCapacity(req.customCapacity());
        client.setCustomRefillRate(req.customRefillRate());
        client.setCustomMaxConcurrent(req.customMaxConcurrent());
        client.setNotes(req.notes());

        ApiClient saved = clientRepository.save(client);
        ruleMatchingService.invalidateClientCache();
        return toDto(saved, 0L, 0L);
    }

    @Transactional
    public ClientSummaryDto setClientStatus(Long id, boolean active) {
        ApiClient client = clientRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Client not found: " + id));
        client.setActive(active);
        ApiClient saved = clientRepository.save(client);
        ruleMatchingService.invalidateClientCache();
        return toDto(saved, 0L, 0L);
    }

    public void resetClientQuota(Long id) {
        ApiClient client = clientRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Client not found: " + id));
        tokenBucketEngine.resetClient(client.getClientId());
    }

    @Transactional
    public void deleteClient(Long id) {
        ApiClient client = clientRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Client not found: " + id));
        tokenBucketEngine.resetClient(client.getClientId());
        clientRepository.delete(client);
        ruleMatchingService.invalidateClientCache();
    }

    private ClientSummaryDto toDto(ApiClient c, long total, long blocked) {
        return new ClientSummaryDto(
            c.getId(),
            c.getClientId(),
            c.getDisplayName(),
            c.getApiKey(),
            c.getTier(),
            c.isActive(),
            c.getCustomCapacity(),
            c.getCustomRefillRate(),
            c.getCustomMaxConcurrent(),
            c.getNotes(),
            total,
            blocked,
            c.getCreatedAt()
        );
    }
}
