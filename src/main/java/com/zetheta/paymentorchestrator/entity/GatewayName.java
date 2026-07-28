package com.zetheta.paymentorchestrator.entity;

/**
 * Canonical identifier for every payment gateway the orchestrator can route to.
 * Carries static metadata so routing logic can make decisions without a DB lookup.
 */
public enum GatewayName {

    STRIPE("Stripe", true, false),
    RAZORPAY("Razorpay", true, false),
    PAYPAL("PayPal", true, false),
    BRAINTREE("Braintree", true, false),
    ADYEN("Adyen", true, false),
    PAYU("PayU", true, false),
    CASHFREE("Cashfree", true, false),
    PHONEPE("PhonePe", true, false),
    PAYTM("Paytm", true, false),
    SQUARE("Square", true, false),

    /** Deterministic in-process stub used in tests and local development. */
    MOCK("Mock Gateway", false, true);

    // ─────────────────────────────────────────────────────────────────────────

    private final String displayName;
    private final boolean supportsWebhooks;
    private final boolean mock;

    GatewayName(String displayName, boolean supportsWebhooks, boolean mock) {
        this.displayName = displayName;
        this.supportsWebhooks = supportsWebhooks;
        this.mock = mock;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean supportsWebhooks() {
        return supportsWebhooks;
    }

    public boolean isMock() {
        return mock;
    }
}
