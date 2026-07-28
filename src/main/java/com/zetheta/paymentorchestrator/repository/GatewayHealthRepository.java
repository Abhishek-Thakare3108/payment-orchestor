package com.zetheta.paymentorchestrator.repository;

import com.zetheta.paymentorchestrator.entity.GatewayHealth;
import com.zetheta.paymentorchestrator.entity.GatewayHealthStatus;
import com.zetheta.paymentorchestrator.entity.GatewayName;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface GatewayHealthRepository extends JpaRepository<GatewayHealth, UUID> {

    // ── By gateway config ─────────────────────────────────────────────────────

    Optional<GatewayHealth> findByGatewayConfigId(UUID gatewayConfigId);

    Optional<GatewayHealth> findByGatewayConfig_GatewayType(GatewayName gatewayName);

    // ── By status ─────────────────────────────────────────────────────────────

    List<GatewayHealth> findByStatus(GatewayHealthStatus status);

    List<GatewayHealth> findByStatusIn(List<GatewayHealthStatus> statuses);

    // ── Routable gateways ─────────────────────────────────────────────────────

    @Query("""
        SELECT gh FROM GatewayHealth gh
        WHERE gh.status IN (
            com.zetheta.paymentorchestrator.entity.GatewayHealthStatus.HEALTHY,
            com.zetheta.paymentorchestrator.entity.GatewayHealthStatus.DEGRADED,
            com.zetheta.paymentorchestrator.entity.GatewayHealthStatus.HALF_OPEN
        )
        ORDER BY gh.gatewayConfig.routingPriority ASC
        """)
    List<GatewayHealth> findAllRoutable();

    // ── Circuit-breaker reset ─────────────────────────────────────────────────

    /**
     * Finds gateways whose circuit-breaker reset timer has elapsed
     * so the scheduler can transition them from CIRCUIT_OPEN to HALF_OPEN.
     */
    @Query("""
        SELECT gh FROM GatewayHealth gh
        WHERE gh.status = com.zetheta.paymentorchestrator.entity.GatewayHealthStatus.CIRCUIT_OPEN
        AND gh.circuitBreakerResetAt IS NOT NULL
        AND gh.circuitBreakerResetAt <= :now
        """)
    List<GatewayHealth> findCircuitOpenReadyForReset(@Param("now") Instant now);

    // ── Consecutive failure threshold ─────────────────────────────────────────

    @Query("""
        SELECT gh FROM GatewayHealth gh
        WHERE gh.consecutiveFailures >= gh.gatewayConfig.maxConsecutiveFailures
        AND gh.status NOT IN (
            com.zetheta.paymentorchestrator.entity.GatewayHealthStatus.CIRCUIT_OPEN,
            com.zetheta.paymentorchestrator.entity.GatewayHealthStatus.DISABLED,
            com.zetheta.paymentorchestrator.entity.GatewayHealthStatus.MAINTENANCE
        )
        """)
    List<GatewayHealth> findExceedingFailureThreshold();

    // ── Bulk status update ────────────────────────────────────────────────────

    @Modifying
    @Query("""
        UPDATE GatewayHealth gh
        SET gh.status = :newStatus,
            gh.consecutiveFailures = 0,
            gh.circuitBreakerResetAt = NULL,
            gh.updatedAt = :now
        WHERE gh.id = :id
        """)
    int resetCircuitBreaker(
            @Param("id") UUID id,
            @Param("newStatus") GatewayHealthStatus newStatus,
            @Param("now") Instant now);
}
