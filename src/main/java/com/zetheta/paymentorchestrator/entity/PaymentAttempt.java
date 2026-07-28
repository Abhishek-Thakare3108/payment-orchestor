package com.zetheta.paymentorchestrator.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(
    name = "payment_attempts",
    indexes = {
        @Index(name = "idx_attempt_transaction_id",  columnList = "transaction_id"),
        @Index(name = "idx_attempt_gateway",         columnList = "gateway"),
        @Index(name = "idx_attempt_status",          columnList = "status"),
        @Index(name = "idx_attempt_gateway_txn_id",  columnList = "gatewayTransactionId")
    }
)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class PaymentAttempt extends BaseEntity {

    // ── Parent ────────────────────────────────────────────────────────────────

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "transaction_id", nullable = false)
    private Transaction transaction;

    // ── Attempt identity ──────────────────────────────────────────────────────

    @Column(nullable = false)
    private int attemptNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private GatewayName gateway;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AttemptStatus status;

    // ── Financial snapshot at time of attempt ─────────────────────────────────

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    // ── Gateway response ──────────────────────────────────────────────────────

    private String gatewayTransactionId;

    private String gatewayReferenceId;

    @Column(columnDefinition = "TEXT")
    private String gatewayRawResponse;

    private String errorCode;

    @Column(columnDefinition = "TEXT")
    private String errorMessage;

    private boolean retryable;

    // ── Timing ────────────────────────────────────────────────────────────────

    private Instant sentAt;

    private Instant respondedAt;

    /** Round-trip latency in milliseconds. */
    private Long latencyMs;
}
