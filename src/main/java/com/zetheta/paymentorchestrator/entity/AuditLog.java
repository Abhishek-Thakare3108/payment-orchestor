package com.zetheta.paymentorchestrator.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(
    name = "audit_logs",
    indexes = {
        @Index(name = "idx_audit_transaction_id",   columnList = "transaction_id"),
        @Index(name = "idx_audit_action",           columnList = "action"),
        @Index(name = "idx_audit_from_state",       columnList = "fromState"),
        @Index(name = "idx_audit_to_state",         columnList = "toState"),
        @Index(name = "idx_audit_performed_by",     columnList = "performedBy")
    }
)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AuditLog extends BaseEntity {

    // ── Transaction link ──────────────────────────────────────────────────────

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "transaction_id", nullable = false)
    private Transaction transaction;

    // ── Action label ──────────────────────────────────────────────────────────

    /** Human-readable action name, e.g. "STATE_TRANSITION", "WEBHOOK_RECEIVED". */
    @Column(nullable = false)
    private String action;

    // ── Internal FSM state change ─────────────────────────────────────────────

    @Enumerated(EnumType.STRING)
    private TransactionState fromState;

    @Enumerated(EnumType.STRING)
    private TransactionState toState;

    /** The TransitionEvent that drove this state change. */
    @Column
    private String transitionEvent;

    // ── External status change ────────────────────────────────────────────────

    @Enumerated(EnumType.STRING)
    private PaymentStatus fromStatus;

    @Enumerated(EnumType.STRING)
    private PaymentStatus toStatus;

    // ── Gateway context ───────────────────────────────────────────────────────

    @Enumerated(EnumType.STRING)
    private GatewayName gateway;

    /** Full JSON response body from the gateway — stored for debugging and reconciliation. */
    @Column(columnDefinition = "TEXT")
    private String gatewayResponse;

    // ── Actor ─────────────────────────────────────────────────────────────────

    /** System component or user that triggered the action, e.g. "system", "webhook", "admin". */
    @Column(nullable = false)
    private String performedBy;

    // ── Supplementary data ────────────────────────────────────────────────────

    /** Arbitrary JSON metadata — error messages, retry counts, amounts, etc. */
    @Column(columnDefinition = "TEXT")
    private String metadata;

    /** Correlation ID for distributed tracing (e.g. X-Request-ID header value). */
    private String correlationId;
}
