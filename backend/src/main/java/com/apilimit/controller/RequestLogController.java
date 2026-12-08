package com.apilimit.controller;

import com.apilimit.domain.entity.RequestLog;
import com.apilimit.domain.enums.RequestDecision;
import com.apilimit.repository.RequestLogRepository;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/logs")
public class RequestLogController {

    private final RequestLogRepository requestLogRepository;

    public RequestLogController(RequestLogRepository requestLogRepository) {
        this.requestLogRepository = requestLogRepository;
    }

    @GetMapping
    public Page<RequestLog> getLogs(
        @RequestParam(required = false) RequestDecision decision,
        @RequestParam(required = false) String clientId,
        @RequestParam(required = false) String endpoint,
        @RequestParam(required = false) String search,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "25") int size
    ) {
        int clampedSize = Math.max(1, Math.min(size, 100));
        return requestLogRepository.searchLogs(
            decision,
            blankToNull(clientId),
            blankToNull(endpoint),
            blankToNull(search),
            from,
            to,
            PageRequest.of(Math.max(0, page), clampedSize)
        );
    }

    @GetMapping("/violations")
    public Page<RequestLog> getViolations(
        @RequestParam(defaultValue = "60") int windowMinutes,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "25") int size
    ) {
        Instant since = Instant.now().minus(Math.max(1, windowMinutes), ChronoUnit.MINUTES);
        int clampedSize = Math.max(1, Math.min(size, 100));
        return requestLogRepository.findViolations(since, PageRequest.of(Math.max(0, page), clampedSize));
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> exportCsv(
        @RequestParam(required = false) RequestDecision decision,
        @RequestParam(required = false) String search
    ) {
        Page<RequestLog> rows = requestLogRepository.searchLogs(
            decision,
            null,
            null,
            blankToNull(search),
            null,
            null,
            PageRequest.of(0, 500)
        );

        StringBuilder sb = new StringBuilder();
        sb.append("id,requestId,timestamp,clientId,tier,method,endpoint,decision,httpStatus,tokensRemaining,bucketCapacity,activeConcurrent,maxConcurrent,latencyMs,ruleName,reason\n");
        for (RequestLog r : rows.getContent()) {
            sb.append(r.getId()).append(',')
                .append(csv(r.getRequestId())).append(',')
                .append(csv(r.getCreatedAt() != null ? r.getCreatedAt().toString() : "")).append(',')
                .append(csv(r.getClientId())).append(',')
                .append(csv(r.getClientTier())).append(',')
                .append(csv(r.getHttpMethod())).append(',')
                .append(csv(r.getEndpoint())).append(',')
                .append(r.getDecision()).append(',')
                .append(r.getHttpStatus()).append(',')
                .append(r.getTokensRemaining()).append(',')
                .append(r.getBucketCapacity()).append(',')
                .append(r.getActiveConcurrent()).append(',')
                .append(r.getMaxConcurrent()).append(',')
                .append(r.getLatencyMs()).append(',')
                .append(csv(r.getRuleName())).append(',')
                .append(csv(r.getReason())).append('\n');
        }

        byte[] bytes = sb.toString().getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=rate-limit-logs.csv")
            .contentType(MediaType.parseMediaType("text/csv"))
            .body(bytes);
    }

    private String blankToNull(String val) {
        return (val == null || val.isBlank()) ? null : val.trim();
    }

    private String csv(String value) {
        if (value == null) return "";
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
