package com.zetheta.paymentorchestrator.entity;

/**
 * Internal FSM state of a Transaction as it moves through the orchestration pipeline.
 * Distinct from PaymentStatus which is the external-facing status exposed to clients.
 *
 * Full transition graph:
 *
 *   CREATED ──────────────────────────────────► ROUTE_SELECTED
 *   ROUTE_SELECTED ───────────────────────────► AUTH_INITIATED
 *   AUTH_INITIATED ───────────────────────────► AUTHORISED
 *                  ───────────────────────────► AUTH_FAILED
 *                  ───────────────────────────► AUTH_TIMEOUT
 *   AUTHORISED ──────────────────────────────► CAPTURE_INITIATED
 *              ──────────────────────────────► REFUND_INITIATED   (void before capture)
 *              ──────────────────────────────► FAILED             (void / hard decline)
 *   AUTH_FAILED ─────────────────────────────► ROUTE_SELECTED     (retry / failover)
 *               ─────────────────────────────► FAILED             (retries exhausted)
 *   AUTH_TIMEOUT ────────────────────────────► ROUTE_SELECTED     (retry)
 *                ────────────────────────────► FAILED             (retries exhausted)
 *   CAPTURE_INITIATED ───────────────────────► CAPTURED
 *                     ───────────────────────► PARTIALLY_CAPTURED
 *                     ───────────────────────► CAPTURE_FAILED
 *   CAPTURED ────────────────────────────────► SETTLED
 *            ────────────────────────────────► REFUND_INITIATED
 *   PARTIALLY_CAPTURED ──────────────────────► CAPTURED           (remaining captured)
 *                      ──────────────────────► REFUND_INITIATED
 *                      ──────────────────────► CAPTURE_FAILED
 *   CAPTURE_FAILED ──────────────────────────► CAPTURE_INITIATED  (retry)
 *                  ──────────────────────────► FAILED
 *   REFUND_INITIATED ────────────────────────► REFUNDED
 *                    ────────────────────────► FAILED             (refund failed)
 *   SETTLED ─────────────────────────────────► REFUND_INITIATED
 *   FAILED  ─────────────────────────────────► ROUTE_SELECTED     (external retry)
 *   REFUNDED, SETTLED ───────────────────────► (terminal — no further transitions)
 */
public enum TransactionState {

    // ── Initialisation ────────────────────────────────────────────────────────

    CREATED("Created"),

    // ── Routing ───────────────────────────────────────────────────────────────

    ROUTE_SELECTED("Route Selected"),

    FAILOVER_IN_PROGRESS("Failover In Progress"),

    // ── Authorisation ─────────────────────────────────────────────────────────

    AUTH_INITIATED("Auth Initiated"),

    AUTHORISED("Authorised"),

    AUTH_FAILED("Auth Failed"),

    AUTH_TIMEOUT("Auth Timeout"),

    // ── Capture ───────────────────────────────────────────────────────────────

    CAPTURE_INITIATED("Capture Initiated"),

    CAPTURED("Captured"),

    PARTIALLY_CAPTURED("Partially Captured"),

    CAPTURE_FAILED("Capture Failed"),

    // ── Refund ────────────────────────────────────────────────────────────────

    REFUND_INITIATED("Refund Initiated"),

    REFUNDED("Refunded"),

    // ── Settlement ────────────────────────────────────────────────────────────

    SETTLED("Settled"),

    // ── Terminal failure ──────────────────────────────────────────────────────

    FAILED("Failed"),

    // ── Ancillary (kept for backward compatibility) ───────────────────────────

    IDEMPOTENCY_CHECKED("Idempotency Checked"),

    GATEWAY_SELECTED("Gateway Selected"),

    ATTEMPT_IN_PROGRESS("Attempt In Progress"),

    ATTEMPT_SUCCEEDED("Attempt Succeeded"),

    ATTEMPT_FAILED("Attempt Failed"),

    RETRYING("Retrying"),

    AWAITING_CONFIRMATION("Awaiting Confirmation"),

    CONFIRMED("Confirmed"),

    AUTHORISATION_VOIDED("Authorisation Voided"),

    REFUND_IN_PROGRESS("Refund In Progress"),

    REFUND_FAILED("Refund Failed"),

    DISPUTED("Disputed"),

    DISPUTE_WON("Dispute Won"),

    DISPUTE_LOST("Dispute Lost"),

    TERMINAL_FAILED("Terminal Failed"),

    CANCELLED("Cancelled"),

    EXPIRED("Expired");

    // ─────────────────────────────────────────────────────────────────────────

    private final String displayName;

    TransactionState(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isTerminal() {
        return this == REFUNDED
            || this == SETTLED
            || this == FAILED
            || this == CONFIRMED
            || this == CAPTURED
            || this == TERMINAL_FAILED
            || this == CANCELLED
            || this == EXPIRED
            || this == DISPUTE_WON
            || this == DISPUTE_LOST
            || this == AUTHORISATION_VOIDED;
    }

    public boolean isSuccessful() {
        return this == CAPTURED || this == SETTLED || this == CONFIRMED;
    }

    public boolean isRefundable() {
        return this == CAPTURED || this == PARTIALLY_CAPTURED || this == SETTLED || this == CONFIRMED;
    }

    public boolean isAuthFailure() {
        return this == AUTH_FAILED || this == AUTH_TIMEOUT;
    }
}
