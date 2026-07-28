package com.zetheta.paymentorchestrator.entity;

/**
 * Lifecycle states of a refund request.
 *
 * Transitions:
 *   REQUESTED → PENDING_APPROVAL → APPROVED → PROCESSING → SUCCESS
 *   REQUESTED → PENDING_APPROVAL → REJECTED
 *   PROCESSING → FAILED → PROCESSING (retry)
 *   PROCESSING → FAILED (exhausted) → terminal
 *   SUCCESS → REVERSED (chargeback reversal of a completed refund)
 *   Any non-terminal → CANCELLED
 */
public enum RefundStatus {

    /** Refund request received; not yet reviewed. */
    REQUESTED("Requested"),

    /** Refund is awaiting manual or automated approval. */
    PENDING_APPROVAL("Pending Approval"),

    /** Refund approved; queued for gateway submission. */
    APPROVED("Approved"),

    /** Refund request has been rejected. */
    REJECTED("Rejected"),

    /** Refund submitted to the gateway and being processed. */
    PROCESSING("Processing"),

    /** Refund completed successfully; funds returned to customer. */
    SUCCESS("Success"),

    /**
     * Only part of the original amount was refunded.
     * A follow-up refund may be raised for the remainder.
     */
    PARTIALLY_REFUNDED("Partially Refunded"),

    /** Refund attempt failed at the gateway. */
    FAILED("Failed"),

    /**
     * A previously completed refund was reversed by the gateway
     * (e.g. due to a chargeback on the original transaction).
     */
    REVERSED("Reversed"),

    /** Refund was cancelled before reaching the gateway. */
    CANCELLED("Cancelled");

    // ─────────────────────────────────────────────────────────────────────────

    private final String displayName;

    RefundStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isTerminal() {
        return this == SUCCESS
            || this == REJECTED
            || this == REVERSED
            || this == CANCELLED;
    }

    public boolean isPending() {
        return this == REQUESTED || this == PENDING_APPROVAL || this == APPROVED || this == PROCESSING;
    }
}
