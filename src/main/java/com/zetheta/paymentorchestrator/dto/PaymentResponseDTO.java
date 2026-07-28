package com.zetheta.paymentorchestrator.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.zetheta.paymentorchestrator.entity.GatewayName;
import com.zetheta.paymentorchestrator.entity.PaymentMethod;
import com.zetheta.paymentorchestrator.entity.PaymentStatus;
import com.zetheta.paymentorchestrator.entity.TransactionState;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class PaymentResponseDTO {

    // ── Identity ──────────────────────────────────────────────────────────────

    private UUID transactionId;

    private String orderId;

    // ── Financial ─────────────────────────────────────────────────────────────

    private BigDecimal amount;

    private String currency;

    // ── Status ────────────────────────────────────────────────────────────────

    /** External-facing status safe to return to merchants and customers. */
    private PaymentStatus status;

    /** Human-readable label for the status (e.g. "Requires Action"). */
    private String statusDisplayName;

    /**
     * Internal orchestration state — only included in responses to
     * internal/admin callers. Omitted from merchant-facing responses.
     */
    private TransactionState internalState;

    // ── Payment method ────────────────────────────────────────────────────────

    private PaymentMethod paymentMethod;

    private PaymentRequestDTO.CaptureMethod captureMethod;

    // ── Gateway ───────────────────────────────────────────────────────────────

    private GatewayName gateway;

    private String gatewayTransactionId;

    private int attemptCount;

    // ── Customer ──────────────────────────────────────────────────────────────

    private String customerId;

    private String customerEmail;

    // ── Next action (redirect / OTP flows) ───────────────────────────────────

    /**
     * Present when status is REQUIRES_ACTION or REDIRECTED.
     * Contains the URL the customer must visit to complete the payment.
     */
    private String redirectUrl;

    /**
     * Structured next-action descriptor for the client SDK
     * (e.g. type=redirect_to_url, type=use_stripe_sdk).
     */
    private NextActionDTO nextAction;

    // ── Failure ───────────────────────────────────────────────────────────────

    private String failureReason;

    private String failureCode;

    // ── Timestamps ────────────────────────────────────────────────────────────

    private Instant createdAt;

    private Instant updatedAt;

    private Instant processedAt;

    private Instant expiresAt;

    // ── Extensibility ─────────────────────────────────────────────────────────

    private Map<String, String> metadata;

    // ── Nested DTO ────────────────────────────────────────────────────────────

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public static class NextActionDTO {

        /** e.g. "redirect_to_url", "use_sdk", "display_otp_input" */
        private String type;

        private String redirectUrl;

        /** ISO 8601 expiry for the action window (e.g. UPI collect timeout). */
        private Instant expiresAt;
    }
}
