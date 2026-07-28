package com.zetheta.paymentorchestrator.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(
    name = "gateway_metrics",
    indexes = {
        @Index(name = "idx_gw_metrics_config_id",  columnList = "gateway_config_id"),
        @Index(name = "idx_gw_metrics_window",     columnList = "windowStart, windowEnd")
    }
)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class GatewayMetrics extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "gateway_config_id", nullable = false)
    private GatewayConfig gatewayConfig;

    // ── Time window ───────────────────────────────────────────────────────────

    @Column(nullable = false)
    private Instant windowStart;

    @Column(nullable = false)
    private Instant windowEnd;

    // ── Volume ────────────────────────────────────────────────────────────────

    @Column(nullable = false)
    private long totalAttempts;

    @Column(nullable = false)
    private long successCount;

    @Column(nullable = false)
    private long failureCount;

    @Column(nullable = false)
    private long timeoutCount;

    // ── Rates ─────────────────────────────────────────────────────────────────

    /** 0.00 – 100.00 */
    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal successRate;

    // ── Latency (milliseconds) ────────────────────────────────────────────────

    private Long avgLatencyMs;

    private Long p95LatencyMs;

    private Long p99LatencyMs;

    // ── Financial ─────────────────────────────────────────────────────────────

    @Column(precision = 19, scale = 4)
    private BigDecimal totalAmountProcessed;

    @Column(length = 3)
    private String currency;
}
