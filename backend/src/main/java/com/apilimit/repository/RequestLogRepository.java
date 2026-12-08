package com.apilimit.repository;

import com.apilimit.domain.entity.RequestLog;
import com.apilimit.domain.enums.RequestDecision;
import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RequestLogRepository extends JpaRepository<RequestLog, Long> {

    @Query("""
        SELECT r FROM RequestLog r
        WHERE (:decision IS NULL OR r.decision = :decision)
          AND (:clientId IS NULL OR LOWER(r.clientId) LIKE LOWER(CONCAT('%', :clientId, '%')))
          AND (:endpoint IS NULL OR LOWER(r.endpoint) LIKE LOWER(CONCAT('%', :endpoint, '%')))
          AND (:search IS NULL OR LOWER(r.clientId) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(r.endpoint) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(r.requestId) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(COALESCE(r.ruleName, '')) LIKE LOWER(CONCAT('%', :search, '%')))
          AND (:fromTime IS NULL OR r.createdAt >= :fromTime)
          AND (:toTime IS NULL OR r.createdAt <= :toTime)
        ORDER BY r.createdAt DESC, r.id DESC
    """)
    Page<RequestLog> searchLogs(
        @Param("decision") RequestDecision decision,
        @Param("clientId") String clientId,
        @Param("endpoint") String endpoint,
        @Param("search") String search,
        @Param("fromTime") Instant fromTime,
        @Param("toTime") Instant toTime,
        Pageable pageable
    );

    @Query("""
        SELECT r FROM RequestLog r
        WHERE r.decision <> com.apilimit.domain.enums.RequestDecision.ALLOWED
          AND (:fromTime IS NULL OR r.createdAt >= :fromTime)
        ORDER BY r.createdAt DESC, r.id DESC
    """)
    Page<RequestLog> findViolations(@Param("fromTime") Instant fromTime, Pageable pageable);

    long countByCreatedAtAfter(Instant since);

    long countByDecisionAndCreatedAtAfter(RequestDecision decision, Instant since);

    long countByDecisionNotAndCreatedAtAfter(RequestDecision decision, Instant since);

    @Query("SELECT COALESCE(AVG(r.latencyMs), 0) FROM RequestLog r WHERE r.createdAt >= :since")
    double findAverageLatencySince(@Param("since") Instant since);

    @Query("SELECT r.latencyMs FROM RequestLog r WHERE r.createdAt >= :since ORDER BY r.latencyMs ASC")
    List<Long> findSortedLatenciesSince(@Param("since") Instant since);

    @Query("""
        SELECT r.clientId,
               COUNT(r),
               SUM(CASE WHEN r.decision = com.apilimit.domain.enums.RequestDecision.ALLOWED THEN 1 ELSE 0 END),
               SUM(CASE WHEN r.decision <> com.apilimit.domain.enums.RequestDecision.ALLOWED THEN 1 ELSE 0 END),
               MAX(r.createdAt)
        FROM RequestLog r
        WHERE r.createdAt >= :since
        GROUP BY r.clientId
        ORDER BY SUM(CASE WHEN r.decision <> com.apilimit.domain.enums.RequestDecision.ALLOWED THEN 1 ELSE 0 END) DESC, COUNT(r) DESC
    """)
    List<Object[]> findTopClientsSummarySince(@Param("since") Instant since, Pageable pageable);

    @Query("""
        SELECT r.endpoint,
               COUNT(r),
               SUM(CASE WHEN r.decision = com.apilimit.domain.enums.RequestDecision.ALLOWED THEN 1 ELSE 0 END),
               SUM(CASE WHEN r.decision <> com.apilimit.domain.enums.RequestDecision.ALLOWED THEN 1 ELSE 0 END),
               COALESCE(AVG(r.latencyMs), 0)
        FROM RequestLog r
        WHERE r.createdAt >= :since
        GROUP BY r.endpoint
        ORDER BY COUNT(r) DESC
    """)
    List<Object[]> findEndpointBreakdownSince(@Param("since") Instant since);

    @Query("SELECT r FROM RequestLog r WHERE r.createdAt >= :since ORDER BY r.createdAt ASC")
    List<RequestLog> findAllSinceOrderByCreatedAtAsc(@Param("since") Instant since);

    @Query("""
        SELECT r.clientId,
               COUNT(r),
               SUM(CASE WHEN r.decision <> com.apilimit.domain.enums.RequestDecision.ALLOWED THEN 1 ELSE 0 END)
        FROM RequestLog r
        GROUP BY r.clientId
    """)
    List<Object[]> findLifetimeClientStats();
}
