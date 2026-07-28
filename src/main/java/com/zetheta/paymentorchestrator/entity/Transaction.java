package com.zetheta.paymentorchestrator.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
    name = "transactions",
    indexes = {
        @Index(name = "idx_txn_order_id",        columnList = "orderId",        unique = true),
        @Index(name = "idx_txn_status",           columnList = "status"),
        @Index(name = "idx_txn_customer_id",      columnList = "customerId"),
        @Index(name = "idx_txn_idempotency_key",  columnList = "idempotencyKey", unique = true)
    }
)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Transaction extends BaseEntity {

    // ── Order identity ────────────────────────────────────────────────────────

    @Column(nullable = false, unique = true)
    private String orderId;

    @Column(nullable = false, unique = true)
    private String idempotencyKey;

    // ── Financial ─────────────────────────────────────────────────────────────

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    // ── Classification ────────────────────────────────────────────────────────

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransactionState internalState;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentMethod paymentMethod;

    // ── Customer ──────────────────────────────────────────────────────────────

    private String customerId;

    private String customerEmail;

    @Column(columnDefinition = "TEXT")
    private String description;

    // ── Gateway result (denormalised from winning attempt) ────────────────────

    @Enumerated(EnumType.STRING)
    private GatewayName successfulGateway;

    private String gatewayTransactionId;

    private String failureReason;

    private int retryCount;

    // ── Timestamps ────────────────────────────────────────────────────────────

    private Instant processedAt;

    private Instant expiresAt;

    // ── Relationships ─────────────────────────────────────────────────────────

    @OneToMany(mappedBy = "transaction", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<PaymentAttempt> attempts = new ArrayList<>();

    @OneToMany(mappedBy = "transaction", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<Refund> refunds = new ArrayList<>();

    @OneToMany(mappedBy = "transaction", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<AuditLog> auditLogs = new ArrayList<>();
}
