package com.zetheta.paymentorchestrator.entity;

/**
 * Payment instrument or channel used to fund a transaction.
 * requiresRedirect indicates whether the customer must leave the merchant page
 * to complete authentication (e.g. 3DS, UPI collect, net banking).
 */
public enum PaymentMethod {

    // ── Card ──────────────────────────────────────────────────────────────────
    CREDIT_CARD("Credit Card", false),
    DEBIT_CARD("Debit Card", false),
    PREPAID_CARD("Prepaid Card", false),

    // ── Bank ──────────────────────────────────────────────────────────────────
    NET_BANKING("Net Banking", true),
    BANK_TRANSFER("Bank Transfer", false),
    DIRECT_DEBIT("Direct Debit", false),
    CHEQUE("Cheque", false),

    // ── UPI ───────────────────────────────────────────────────────────────────
    UPI_COLLECT("UPI Collect", true),
    UPI_INTENT("UPI Intent", true),
    UPI_QR("UPI QR Code", false),

    // ── Wallet ────────────────────────────────────────────────────────────────
    WALLET("Digital Wallet", false),
    PAYTM_WALLET("Paytm Wallet", false),
    PHONEPE_WALLET("PhonePe Wallet", false),
    AMAZON_PAY("Amazon Pay", false),

    // ── Buy Now Pay Later ─────────────────────────────────────────────────────
    BNPL("Buy Now Pay Later", true),

    // ── Crypto ────────────────────────────────────────────────────────────────
    CRYPTO("Cryptocurrency", false),

    // ── Other ─────────────────────────────────────────────────────────────────
    EMI("EMI", false),
    CASH_ON_DELIVERY("Cash on Delivery", false);

    // ─────────────────────────────────────────────────────────────────────────

    private final String displayName;
    private final boolean requiresRedirect;

    PaymentMethod(String displayName, boolean requiresRedirect) {
        this.displayName = displayName;
        this.requiresRedirect = requiresRedirect;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean requiresRedirect() {
        return requiresRedirect;
    }

    public boolean isCard() {
        return this == CREDIT_CARD || this == DEBIT_CARD || this == PREPAID_CARD;
    }

    public boolean isUpi() {
        return this == UPI_COLLECT || this == UPI_INTENT || this == UPI_QR;
    }

    public boolean isWallet() {
        return this == WALLET || this == PAYTM_WALLET || this == PHONEPE_WALLET || this == AMAZON_PAY;
    }
}
