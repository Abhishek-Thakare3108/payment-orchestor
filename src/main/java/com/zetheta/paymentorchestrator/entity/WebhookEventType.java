package com.zetheta.paymentorchestrator.entity;

/**
 * Canonical event types received from payment gateways via webhooks.
 * Each value maps to one or more gateway-specific event names
 * (e.g. Stripe's "payment_intent.succeeded" → PAYMENT_SUCCEEDED).
 *
 * The category() helper allows the webhook processor to route events
 * to the correct domain handler without a large if-else chain.
 */
public enum WebhookEventType {

    // ── Payment ───────────────────────────────────────────────────────────────

    /** Gateway confirmed the payment was successfully charged. */
    PAYMENT_SUCCEEDED("Payment Succeeded", Category.PAYMENT),

    /** Gateway reported the payment failed. */
    PAYMENT_FAILED("Payment Failed", Category.PAYMENT),

    /** Payment was cancelled before processing. */
    PAYMENT_CANCELLED("Payment Cancelled", Category.PAYMENT),

    /** Payment is pending further processing or customer action. */
    PAYMENT_PENDING("Payment Pending", Category.PAYMENT),

    /** Payment requires customer action (e.g. 3DS, OTP). */
    PAYMENT_ACTION_REQUIRED("Payment Action Required", Category.PAYMENT),

    /** Payment has expired without completion. */
    PAYMENT_EXPIRED("Payment Expired", Category.PAYMENT),

    // ── Authorisation ─────────────────────────────────────────────────────────

    /** Funds successfully authorised on the card. */
    AUTHORIZATION_CREATED("Authorization Created", Category.AUTHORIZATION),

    /** Authorised funds have been captured. */
    AUTHORIZATION_CAPTURED("Authorization Captured", Category.AUTHORIZATION),

    /** Authorisation was voided before capture. */
    AUTHORIZATION_VOIDED("Authorization Voided", Category.AUTHORIZATION),

    /** Authorisation expired without capture. */
    AUTHORIZATION_EXPIRED("Authorization Expired", Category.AUTHORIZATION),

    // ── Refund ────────────────────────────────────────────────────────────────

    /** Refund was successfully processed by the gateway. */
    REFUND_SUCCEEDED("Refund Succeeded", Category.REFUND),

    /** Refund attempt failed at the gateway. */
    REFUND_FAILED("Refund Failed", Category.REFUND),

    /** Refund has been created and is pending processing. */
    REFUND_CREATED("Refund Created", Category.REFUND),

    /** A previously completed refund was reversed. */
    REFUND_REVERSED("Refund Reversed", Category.REFUND),

    /** Partial refund was processed. */
    REFUND_PARTIAL("Partial Refund Processed", Category.REFUND),

    // ── Dispute / Chargeback ──────────────────────────────────────────────────

    /** A dispute or chargeback has been opened by the customer or bank. */
    DISPUTE_CREATED("Dispute Created", Category.DISPUTE),

    /** New evidence has been submitted on an open dispute. */
    DISPUTE_EVIDENCE_SUBMITTED("Dispute Evidence Submitted", Category.DISPUTE),

    /** Dispute has been resolved. */
    DISPUTE_RESOLVED("Dispute Resolved", Category.DISPUTE),

    /** Dispute was closed without a chargeback. */
    DISPUTE_CLOSED("Dispute Closed", Category.DISPUTE),

    /** Chargeback confirmed; funds reversed by the bank. */
    CHARGEBACK_INITIATED("Chargeback Initiated", Category.DISPUTE),

    /** Chargeback reversed in the merchant's favour. */
    CHARGEBACK_REVERSED("Chargeback Reversed", Category.DISPUTE),

    // ── Payout ────────────────────────────────────────────────────────────────

    /** Gateway initiated a payout to the merchant's bank account. */
    PAYOUT_CREATED("Payout Created", Category.PAYOUT),

    /** Payout successfully settled to the merchant's account. */
    PAYOUT_PAID("Payout Paid", Category.PAYOUT),

    /** Payout failed. */
    PAYOUT_FAILED("Payout Failed", Category.PAYOUT),

    /** Payout was cancelled. */
    PAYOUT_CANCELLED("Payout Cancelled", Category.PAYOUT),

    // ── Subscription ─────────────────────────────────────────────────────────

    /** A recurring subscription charge succeeded. */
    SUBSCRIPTION_CHARGED("Subscription Charged", Category.SUBSCRIPTION),

    /** A recurring subscription charge failed. */
    SUBSCRIPTION_CHARGE_FAILED("Subscription Charge Failed", Category.SUBSCRIPTION),

    /** Subscription was cancelled. */
    SUBSCRIPTION_CANCELLED("Subscription Cancelled", Category.SUBSCRIPTION),

    /** Subscription trial period ended. */
    SUBSCRIPTION_TRIAL_ENDED("Subscription Trial Ended", Category.SUBSCRIPTION),

    // ── Gateway / System ──────────────────────────────────────────────────────

    /** Gateway sent a test/ping event to verify webhook endpoint. */
    WEBHOOK_TEST("Webhook Test", Category.SYSTEM),

    /** Event type received from gateway is not recognised. */
    UNKNOWN("Unknown Event", Category.SYSTEM);

    // ─────────────────────────────────────────────────────────────────────────

    private final String displayName;
    private final Category category;

    WebhookEventType(String displayName, Category category) {
        this.displayName = displayName;
        this.category = category;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Category getCategory() {
        return category;
    }

    public boolean isPaymentEvent() {
        return category == Category.PAYMENT || category == Category.AUTHORIZATION;
    }

    public boolean isRefundEvent() {
        return category == Category.REFUND;
    }

    public boolean isDisputeEvent() {
        return category == Category.DISPUTE;
    }

    public boolean requiresTransactionLookup() {
        return this != WEBHOOK_TEST && this != UNKNOWN;
    }

    public enum Category {
        PAYMENT,
        AUTHORIZATION,
        REFUND,
        DISPUTE,
        PAYOUT,
        SUBSCRIPTION,
        SYSTEM
    }
}
