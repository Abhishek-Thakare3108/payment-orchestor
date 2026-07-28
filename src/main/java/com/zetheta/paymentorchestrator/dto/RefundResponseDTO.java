package com.zetheta.paymentorchestrator.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.zetheta.paymentorchestrator.entity.GatewayName;
import com.zetheta.paymentorchestrator.entity.RefundStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class RefundResponseDTO {

    // ── Identity ──────────────────────────────────────────────────────────────

    private UUID refundId;

    private UUID transactionId;

    private String orderId;

    // ── Financial ─────────────────────────────────────────────────────────────

    private BigDecimal refundAmount;

    private BigDecimal originalAmount;

    private String currency;

    // ── Status ────────────────────────────────────────────────────────────────

    private RefundStatus status;

    private String statusDisplayName;

    // ── Gateway ───────────────────────────────────────────────────────────────

    private GatewayName gateway;

    private String gatewayRefundId;

    // ── Failure ───────────────────────────────────────────────────────────────

    private String errorCode;

    private String errorMessage;

    // ── Metadata ──────────────────────────────────────────────────────────────

    private String reason;

    private String initiatedBy;

    // ── Timestamps ────────────────────────────────────────────────────────────

    private Instant createdAt;

    private Instant updatedAt;

    private Instant processedAt;
}
