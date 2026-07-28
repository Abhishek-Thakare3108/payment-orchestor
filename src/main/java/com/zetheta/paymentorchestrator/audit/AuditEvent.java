package com.zetheta.paymentorchestrator.audit;

import com.zetheta.paymentorchestrator.entity.GatewayName;
import com.zetheta.paymentorchestrator.entity.PaymentStatus;
import com.zetheta.paymentorchestrator.entity.Transaction;
import com.zetheta.paymentorchestrator.entity.TransactionState;
import com.zetheta.paymentorchestrator.state.TransitionEvent;
import lombok.Builder;
import lombok.Getter;

/**
 * Immutable value object describing a single auditable event.
 *
 * Build via the static factory methods for the two most common cases,
 * or use the Lombok builder for custom entries.
 *
 * Examples:
 *   AuditEvent.stateTransition(txn, CREATED, ROUTE_SELECTED, GATEWAY_ROUTE_SELECTED, INITIATED, PROCESSING, STRIPE)
 *   AuditEvent.systemAction(txn, "IDEMPOTENCY_HIT", "system")
 */
@Getter
@Builder
public class AuditEvent {

    // ── Required ──────────────────────────────────────────────────────────────

    private final Transaction   transaction;
    private final String        action;
    private final String        performedBy;

    // ── FSM state change ──────────────────────────────────────────────────────

    private final TransactionState fromState;
    private final TransactionState toState;
    private final TransitionEvent  transitionEvent;

    // ── External status change ────────────────────────────────────────────────

    private final PaymentStatus fromStatus;
    private final PaymentStatus toStatus;

    // ── Gateway context ───────────────────────────────────────────────────────

    private final GatewayName gateway;
    private final String      gatewayResponse;

    // ── Supplementary ─────────────────────────────────────────────────────────

    private final String metadata;
    private final String correlationId;

    // ── Static factories ──────────────────────────────────────────────────────

    /**
     * Convenience factory for the most common case: a state machine transition.
     * Called automatically by PaymentStateMachine after every successful transition.
     */
    public static AuditEvent stateTransition(Transaction transaction,
                                             TransactionState fromState,
                                             TransactionState toState,
                                             TransitionEvent  transitionEvent,
                                             PaymentStatus    fromStatus,
                                             PaymentStatus    toStatus,
                                             GatewayName      gateway) {
        return AuditEvent.builder()
                .transaction(transaction)
                .action("STATE_TRANSITION")
                .performedBy("system")
                .fromState(fromState)
                .toState(toState)
                .transitionEvent(transitionEvent)
                .fromStatus(fromStatus)
                .toStatus(toStatus)
                .gateway(gateway)
                .build();
    }

    /**
     * Convenience factory for non-transition system actions
     * (e.g. idempotency hit, webhook received, refund initiated).
     */
    public static AuditEvent systemAction(Transaction transaction,
                                          String      action,
                                          String      performedBy) {
        return AuditEvent.builder()
                .transaction(transaction)
                .action(action)
                .performedBy(performedBy)
                .build();
    }
}
