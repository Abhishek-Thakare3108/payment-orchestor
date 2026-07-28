package com.zetheta.paymentorchestrator.gateway;

import com.zetheta.paymentorchestrator.entity.GatewayName;
import com.zetheta.paymentorchestrator.entity.PaymentMethod;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Immutable input to every gateway operation.
 * Built by the service layer from Transaction + PaymentAttempt — the gateway
 * implementations never receive entity objects directly.
 */
@Getter
@Builder
public class GatewayRequest {

    // ── Identity ──────────────────────────────────────────────────────────────

    private final UUID transactionId;

    private final UUID attemptId;

    /** Merchant's own order reference — used as the gateway's order_id. */
    private final String orderId;

    /** Idempotency key forwarded to the gateway where supported. */
    private final String idempotencyKey;

    // ── Financial ─────────────────────────────────────────────────────────────

    private final BigDecimal amount;

    private final String currency;

    // ── Payment method ────────────────────────────────────────────────────────

    private final PaymentMethod paymentMethod;

    // ── Customer ──────────────────────────────────────────────────────────────

    private final String customerId;

    private final String customerEmail;

    // ── Gateway-specific ──────────────────────────────────────────────────────

    /**
     * Gateway transaction ID from a prior authorize() call.
     * Required for capture() and refund() operations.
     */
    private final String gatewayTransactionId;

    /**
     * Gateway reference ID (e.g. Razorpay order ID, PayU txnId).
     * Required for some gateways during capture/refund.
     */
    private final String gatewayReferenceId;

    /**
     * Amount to capture or refund.
     * If null for capture — full authorised amount is captured.
     * If null for refund  — full transaction amount is refunded.
     */
    private final BigDecimal operationAmount;

    /** Human-readable reason forwarded to the gateway for refunds. */
    private final String refundReason;

    // ── Routing ───────────────────────────────────────────────────────────────

    private final GatewayName targetGateway;

    private final int attemptNumber;
}
