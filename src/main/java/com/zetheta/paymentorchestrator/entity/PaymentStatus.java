package com.zetheta.paymentorchestrator.entity;

/**
 * External-facing status of a payment as visible to the merchant and customer.
 * This is what gets returned in API responses and stored on the Payment/Transaction record.
 *
 * Distinct from TransactionState which models the internal orchestration FSM.
 *
 * Transitions (simplified):
 *   INITIATED → PENDING → PROCESSING → SUCCESS | FAILED
 *   PROCESSING → AUTHORIZED → CAPTURED | AUTHORIZATION_VOIDED
 *   PROCESSING → REQUIRES_ACTION → PROCESSING | FAILED | CANCELLED
 *   SUCCESS → REFUND_PENDING → REFUNDED | PARTIALLY_REFUNDED
 *   SUCCESS → DISPUTED → CHARGEBACK | DISPUTE_RESOLVED
 *   Any non-terminal → CANCELLED | EXPIRED
 */
public enum PaymentStatus {

    // ── Pre-processing ────────────────────────────────────────────────────────

    /** Payment record created; not yet submitted to any gateway. */
    INITIATED("Initiated"),

    /** Submitted to the gateway; awaiting response. */
    PENDING("Pending"),

    /** Gateway is actively processing the charge. */
    PROCESSING("Processing"),

    // ── Card authorisation flow ───────────────────────────────────────────────

    /**
     * Funds have been authorised (reserved) on the card but not yet captured.
     * Typical in hotel/rental pre-auth flows.
     */
    AUTHORIZED("Authorized"),

    /** Authorised funds have been captured and the charge is complete. */
    CAPTURED("Captured"),

    /** Authorisation was released without capturing funds. */
    AUTHORIZATION_VOIDED("Authorization Voided"),

    // ── Async / redirect flows ────────────────────────────────────────────────

    /**
     * Customer action required to complete payment
     * (e.g. 3DS OTP, UPI PIN, net banking login).
     */
    REQUIRES_ACTION("Requires Action"),

    /** Customer has been redirected to the gateway/bank page. */
    REDIRECTED("Redirected"),

    // ── Terminal success ──────────────────────────────────────────────────────

    /** Payment completed successfully. */
    SUCCESS("Success"),

    // ── Refund ────────────────────────────────────────────────────────────────

    /** Refund has been initiated but not yet processed. */
    REFUND_PENDING("Refund Pending"),

    /** Full amount refunded to the customer. */
    REFUNDED("Refunded"),

    /** Only part of the amount has been refunded. */
    PARTIALLY_REFUNDED("Partially Refunded"),

    // ── Dispute ───────────────────────────────────────────────────────────────

    /** Customer or bank has raised a dispute or chargeback. */
    DISPUTED("Disputed"),

    /** Chargeback confirmed; funds forcibly reversed by the bank. */
    CHARGEBACK("Chargeback"),

    /** Dispute resolved (in merchant's or customer's favour). */
    DISPUTE_RESOLVED("Dispute Resolved"),

    // ── Terminal failure ──────────────────────────────────────────────────────

    /** Payment failed at the gateway; all retries exhausted. */
    FAILED("Failed"),

    /** Payment was cancelled by the customer or merchant before completion. */
    CANCELLED("Cancelled"),

    /** Payment window elapsed before the customer completed the flow. */
    EXPIRED("Expired");

    // ─────────────────────────────────────────────────────────────────────────

    private final String displayName;

    PaymentStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isTerminal() {
        return this == SUCCESS
            || this == CAPTURED
            || this == REFUNDED
            || this == CHARGEBACK
            || this == FAILED
            || this == CANCELLED
            || this == EXPIRED
            || this == AUTHORIZATION_VOIDED;
    }

    public boolean isSuccessful() {
        return this == SUCCESS || this == CAPTURED;
    }

    public boolean isRefundable() {
        return this == SUCCESS || this == CAPTURED || this == PARTIALLY_REFUNDED;
    }

    public boolean requiresCustomerAction() {
        return this == REQUIRES_ACTION || this == REDIRECTED;
    }
}
