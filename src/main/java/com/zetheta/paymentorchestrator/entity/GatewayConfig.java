package com.zetheta.paymentorchestrator.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(
    name = "gateway_configs",
    indexes = {
        @Index(name = "idx_gw_config_type",    columnList = "gatewayType", unique = true),
        @Index(name = "idx_gw_config_enabled", columnList = "enabled")
    }
)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class GatewayConfig extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, unique = true)
    private GatewayName gatewayType;

    @Column(nullable = false)
    private String displayName;

    // ── Credentials (store encrypted in production) ───────────────────────────

    @Column(nullable = false, columnDefinition = "TEXT")
    private String apiKey;

    @Column(columnDefinition = "TEXT")
    private String apiSecret;

    @Column(nullable = false)
    private String baseUrl;

    private String webhookSecret;

    // ── Routing ───────────────────────────────────────────────────────────────

    /** Lower value = higher priority in routing. */
    @Column(nullable = false)
    private int routingPriority;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal successRateThreshold;

    /** Maximum consecutive failures before gateway is marked DOWN. */
    @Column(nullable = false)
    private int maxConsecutiveFailures;

    @Column(nullable = false)
    private int timeoutMs;

    @Column(nullable = false)
    private int maxRetries;

    // ── Feature flags ─────────────────────────────────────────────────────────

    @Column(nullable = false)
    private boolean enabled;

    @Column(nullable = false)
    private boolean supportsRefunds;

    @Column(nullable = false)
    private boolean supportsPartialRefunds;

    @Column(nullable = false)
    private boolean supportsWebhooks;

    // ── Relationship ──────────────────────────────────────────────────────────

    @OneToOne(mappedBy = "gatewayConfig", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private GatewayHealth health;
}
