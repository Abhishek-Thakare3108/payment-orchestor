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
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class TransactionResponseDTO {

    // ── Identity ──────────────────────────────────────────────────────────────

    private UUID transactionId;

    private String orderId;

    // ── Financial ─────────────────────────────────────────────────────────────

    private BigDecimal amount;

    private String currency;

    /**
     * Net amount after all successful refunds.
     * Computed field — not stored on the entity.
     */
    private BigDecimal netAmount;

    /**
     * Total amount refunded across all successful refunds.
     * Computed field — not stored on the entity.
     */
    private BigDecimal totalRefunded;

    // ── Status ────────────────────────────────────────────────────────────────

    private PaymentStatus status;

    private String statusDisplayName;

    /**
     * Internal orchestration state.
     * Only populated for internal/admin API responses.
     */
    private TransactionState internalState;

    // ── Payment method ────────────────────────────────────────────────────────

    private PaymentMethod paymentMethod;

    private PaymentRequestDTO.CaptureMethod captureMethod;

    // ── Gateway ───────────────────────────────────────────────────────────────

    private GatewayName successfulGateway;

    private String gatewayTransactionId;

    private int retryCount;

    // ── Customer ──────────────────────────────────────────────────────────────

    private String customerId;

    private String customerEmail;

    // ── Descriptor ────────────────────────────────────────────────────────────

    private String description;

    // ── Failure ───────────────────────────────────────────────────────────────

    private String failureReason;

    // ── Next action ───────────────────────────────────────────────────────────

    private PaymentResponseDTO.NextActionDTO nextAction;

    // ── Timestamps ────────────────────────────────────────────────────────────

    private Instant createdAt;

    private Instant updatedAt;

    private Instant processedAt;

    private Instant expiresAt;

    // ── Embedded collections ──────────────────────────────────────────────────

    /**
     * All gateway charge attempts for this transaction, ordered by attempt number.
     * Included when the caller requests the full transaction detail view.
     */
    private List<PaymentAttemptDTO> attempts;

    /**
     * All refunds raised against this transaction.
     * Included when the caller requests the full transaction detail view.
     */
    private List<RefundResponseDTO> refunds;

    // ── Extensibility ─────────────────────────────────────────────────────────

    private Map<String, String> metadata;
}
