package com.zetheta.paymentorchestrator.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.zetheta.paymentorchestrator.entity.AttemptStatus;
import com.zetheta.paymentorchestrator.entity.GatewayName;
import com.zetheta.paymentorchestrator.entity.PaymentStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class GatewayResponseDTO {

    // ── Source ────────────────────────────────────────────────────────────────

    private GatewayName gatewayName;

    // ── Outcome ───────────────────────────────────────────────────────────────

    private boolean success;

    /** Maps to PaymentStatus for updating the Transaction. */
    private PaymentStatus paymentStatus;

    /** Maps to AttemptStatus for updating the PaymentAttempt. */
    private AttemptStatus attemptStatus;

    // ── Gateway identifiers ───────────────────────────────────────────────────

    /** Gateway's own transaction/charge ID (e.g. Stripe ch_xxx, Razorpay pay_xxx). */
    private String gatewayTransactionId;

    /** Secondary reference ID (e.g. Razorpay order ID, PayPal capture ID). */
    private String gatewayReferenceId;

    // ── Raw response ──────────────────────────────────────────────────────────

    /** Full JSON response body from the gateway — stored for audit and debugging. */
    private String rawResponse;

    // ── Failure details ───────────────────────────────────────────────────────

    private String errorCode;

    private String errorMessage;

    /**
     * True if the failure is transient and the orchestrator should retry
     * (e.g. network timeout, gateway 5xx). False for hard declines.
     */
    private boolean retryable;

    // ── Next action (redirect / async flows) ─────────────────────────────────

    /**
     * Present when the gateway requires a customer action to complete the payment.
     * The service layer maps this into PaymentResponseDTO.NextActionDTO.
     */
    private NextActionDTO nextAction;

    // ── Capture method ────────────────────────────────────────────────────────

    private PaymentRequestDTO.CaptureMethod captureMethod;

    // ── Timing ────────────────────────────────────────────────────────────────

    private Instant respondedAt;

    private Long latencyMs;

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

        private Instant expiresAt;
    }
}
