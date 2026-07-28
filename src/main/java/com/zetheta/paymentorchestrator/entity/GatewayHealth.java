package com.zetheta.paymentorchestrator.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(
    name = "gateway_health",
    indexes = {
        @Index(name = "idx_gw_health_status", columnList = "status")
    }
)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class GatewayHealth extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "gateway_config_id", nullable = false, unique = true)
    private GatewayConfig gatewayConfig;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private GatewayHealthStatus status;

    private int consecutiveFailures;

    private int consecutiveSuccesses;

    /** Average latency of the last N health-check pings in milliseconds. */
    private Long avgLatencyMs;

    private Instant lastCheckedAt;

    private Instant lastSuccessAt;

    private Instant lastFailureAt;

    /** Human-readable reason for current status (e.g. timeout, HTTP 503). */
    @Column(columnDefinition = "TEXT")
    private String statusReason;

    /** Timestamp when the gateway will be re-enabled after a circuit-breaker trip. */
    private Instant circuitBreakerResetAt;
}
