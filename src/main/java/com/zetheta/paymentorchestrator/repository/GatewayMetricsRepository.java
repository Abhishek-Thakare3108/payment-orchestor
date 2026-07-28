package com.zetheta.paymentorchestrator.repository;

import com.zetheta.paymentorchestrator.entity.GatewayMetrics;
import com.zetheta.paymentorchestrator.entity.GatewayName;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface GatewayMetricsRepository extends JpaRepository<GatewayMetrics, UUID> {

    // ── By gateway config ─────────────────────────────────────────────────────

    List<GatewayMetrics> findByGatewayConfigIdOrderByWindowStartDesc(UUID gatewayConfigId);

    List<GatewayMetrics> findByGatewayConfig_GatewayTypeOrderByWindowStartDesc(GatewayName gatewayName);

    // ── Window lookups ────────────────────────────────────────────────────────

    Optional<GatewayMetrics> findByGatewayConfigIdAndWindowStartAndWindowEnd(
            UUID gatewayConfigId, Instant windowStart, Instant windowEnd);

    List<GatewayMetrics> findByGatewayConfigIdAndWindowStartGreaterThanEqualOrderByWindowStartAsc(
            UUID gatewayConfigId, Instant from);

    List<GatewayMetrics> findByGatewayConfigIdAndWindowStartBetweenOrderByWindowStartAsc(
            UUID gatewayConfigId, Instant from, Instant to);

    // ── Cross-gateway comparison ──────────────────────────────────────────────

    /**
     * Returns the most recent metrics window for every gateway,
     * used by the routing engine to compare live success rates.
     */
    @Query("""
        SELECT gm FROM GatewayMetrics gm
        WHERE gm.windowStart = (
            SELECT MAX(gm2.windowStart)
            FROM GatewayMetrics gm2
            WHERE gm2.gatewayConfig.id = gm.gatewayConfig.id
        )
        """)
    List<GatewayMetrics> findLatestWindowPerGateway();

    /**
     * Returns all metrics windows that overlap with the given time range
     * for a specific gateway, used for reporting and reconciliation.
     */
    @Query("""
        SELECT gm FROM GatewayMetrics gm
        WHERE gm.gatewayConfig.gatewayType = :gatewayName
        AND gm.windowStart < :to
        AND gm.windowEnd > :from
        ORDER BY gm.windowStart ASC
        """)
    List<GatewayMetrics> findOverlappingWindows(
            @Param("gatewayName") GatewayName gatewayName,
            @Param("from") Instant from,
            @Param("to") Instant to);

    // ── Aggregated totals ─────────────────────────────────────────────────────

    @Query("""
        SELECT SUM(gm.totalAttempts) FROM GatewayMetrics gm
        WHERE gm.gatewayConfig.gatewayType = :gatewayName
        AND gm.windowStart >= :since
        """)
    Optional<Long> sumTotalAttemptsByGatewaySince(
            @Param("gatewayName") GatewayName gatewayName,
            @Param("since") Instant since);

    @Query("""
        SELECT AVG(gm.successRate) FROM GatewayMetrics gm
        WHERE gm.gatewayConfig.gatewayType = :gatewayName
        AND gm.windowStart >= :since
        """)
    Optional<Double> avgSuccessRateByGatewaySince(
            @Param("gatewayName") GatewayName gatewayName,
            @Param("since") Instant since);
}
