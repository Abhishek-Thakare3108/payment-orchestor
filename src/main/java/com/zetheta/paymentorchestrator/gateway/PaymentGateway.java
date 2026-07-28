package com.zetheta.paymentorchestrator.gateway;

import com.zetheta.paymentorchestrator.dto.GatewayResponseDTO;
import com.zetheta.paymentorchestrator.entity.GatewayName;
import com.zetheta.paymentorchestrator.entity.PaymentMethod;

import java.util.Set;

/**
 * Contract every payment gateway adapter must implement.
 *
 * All methods accept a GatewayRequest and return a GatewayResponseDTO.
 * Implementations must never throw checked exceptions — all failures are
 * expressed as GatewayResponseDTO with success=false and retryable set
 * appropriately so the orchestration layer can decide on retry/failover.
 *
 * Implementations are Spring @Component beans collected by the routing engine.
 */
public interface PaymentGateway {

    /** The gateway this adapter handles. */
    GatewayName getGatewayName();

    /**
     * Payment methods this gateway natively supports.
     * Used by the routing engine for payment-method-fit scoring.
     */
    Set<PaymentMethod> supportedPaymentMethods();

    /**
     * Authorise (reserve) funds without capturing.
     * For IMMEDIATE capture flows, implementations may authorise and capture
     * in a single call and return CAPTURED status directly.
     */
    GatewayResponseDTO authorize(GatewayRequest request);

    /**
     * Capture previously authorised funds.
     * request.getOperationAmount() — amount to capture; null means full amount.
     * request.getGatewayTransactionId() — the auth ID from authorize().
     */
    GatewayResponseDTO capture(GatewayRequest request);

    /**
     * Refund a captured or settled transaction.
     * request.getOperationAmount() — amount to refund; null means full amount.
     * request.getGatewayTransactionId() — the charge/capture ID.
     */
    GatewayResponseDTO refund(GatewayRequest request);

    /**
     * Fetch the current status of a transaction from the gateway.
     * Used by the reconciliation scheduler to resolve stuck PROCESSING records.
     * request.getGatewayTransactionId() — the gateway's own transaction ID.
     */
    GatewayResponseDTO fetchStatus(GatewayRequest request);

    /**
     * Lightweight health check — called by the circuit breaker scheduler.
     * Must not throw; return false on any error.
     */
    boolean isHealthy();
}
