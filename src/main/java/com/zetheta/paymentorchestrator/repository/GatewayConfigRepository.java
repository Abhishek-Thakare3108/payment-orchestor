package com.zetheta.paymentorchestrator.repository;

import com.zetheta.paymentorchestrator.entity.GatewayConfig;
import com.zetheta.paymentorchestrator.entity.GatewayName;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface GatewayConfigRepository extends JpaRepository<GatewayConfig, UUID> {

    // ── Unique lookup ─────────────────────────────────────────────────────────

    Optional<GatewayConfig> findByGatewayType(GatewayName gatewayType);

    boolean existsByGatewayType(GatewayName gatewayType);

    // ── Enabled gateways ──────────────────────────────────────────────────────

    List<GatewayConfig> findByEnabledTrueOrderByRoutingPriorityAsc();

    List<GatewayConfig> findByEnabledFalse();

    // ── Feature capability filters ────────────────────────────────────────────

    List<GatewayConfig> findByEnabledTrueAndSupportsRefundsTrueOrderByRoutingPriorityAsc();

    List<GatewayConfig> findByEnabledTrueAndSupportsPartialRefundsTrueOrderByRoutingPriorityAsc();

    List<GatewayConfig> findByEnabledTrueAndSupportsWebhooksTrueOrderByRoutingPriorityAsc();

    // ── Routing candidates ────────────────────────────────────────────────────

    /**
     * Returns all enabled gateways ordered by routing priority,
     * joined with their health record so the router can filter
     * by health status in a single query.
     */
    @Query("""
        SELECT gc FROM GatewayConfig gc
        LEFT JOIN FETCH gc.health gh
        WHERE gc.enabled = true
        ORDER BY gc.routingPriority ASC
        """)
    List<GatewayConfig> findAllEnabledWithHealth();
}
