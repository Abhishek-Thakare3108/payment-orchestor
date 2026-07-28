package com.zetheta.paymentorchestrator.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(
    name = "refunds",
    indexes = {
        @Index(name = "idx_refund_transaction_id",  columnList = "transaction_id"),
        @Index(name = "idx_refund_attempt_id",      columnList = "payment_attempt_id"),
        @Index(name = "idx_refund_status",          columnList = "status"),
        @Index(name = "idx_refund_gateway_ref",     columnList = "gatewayRefundId")
    }
)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Refund extends BaseEntity {

    // ── Parents ───────────────────────────────────────────────────────────────

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "transaction_id", nullable = false)
    private Transaction transaction;

    /** The specific attempt whose charge is being reversed. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payment_attempt_id", nullable = false)
    private PaymentAttempt paymentAttempt;

    // ── Financial ─────────────────────────────────────────────────────────────

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    // ── Status ────────────────────────────────────────────────────────────────

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RefundStatus status;

    // ── Gateway response ──────────────────────────────────────────────────────

    @Enumerated(EnumType.STRING)
    private GatewayName gateway;

    private String gatewayRefundId;

    @Column(columnDefinition = "TEXT")
    private String gatewayRawResponse;

    private String errorCode;

    @Column(columnDefinition = "TEXT")
    private String errorMessage;

    // ── Metadata ──────────────────────────────────────────────────────────────

    @Column(columnDefinition = "TEXT")
    private String reason;

    private String initiatedBy;

    private Instant processedAt;
}
