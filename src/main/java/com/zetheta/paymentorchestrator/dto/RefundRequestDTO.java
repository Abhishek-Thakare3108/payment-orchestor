package com.zetheta.paymentorchestrator.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class RefundRequestDTO {

    // ── Idempotency ───────────────────────────────────────────────────────────

    /**
     * Idempotency key for this refund operation.
     * Populated from the X-Idempotency-Key request header by the controller.
     */
    @NotBlank(message = "Idempotency key is required")
    @Size(max = 255, message = "Idempotency key must not exceed 255 characters")
    private String idempotencyKey;

    // ── Amount ────────────────────────────────────────────────────────────────

    /**
     * Amount to refund. If null, the full transaction amount is refunded.
     * Must not exceed the original transaction amount minus any prior refunds.
     */
    @Valid
    private MoneyDTO refundAmount;

    // ── Reason ────────────────────────────────────────────────────────────────

    @NotNull(message = "Refund reason is required")
    private RefundReason reason;

    @Size(max = 1000, message = "Additional notes must not exceed 1000 characters")
    private String notes;

    // ── Line items (optional — for itemised partial refunds) ──────────────────

    @Valid
    @Size(max = 100, message = "Line items must not exceed 100 entries")
    private List<LineItemDTO> lineItems;

    // ── Extensibility ─────────────────────────────────────────────────────────

    @Size(max = 20, message = "Metadata must not exceed 20 entries")
    private Map<@Size(max = 50) String, @Size(max = 500) String> metadata;

    // ── Nested types ──────────────────────────────────────────────────────────

    public enum RefundReason {
        DUPLICATE,
        FRAUDULENT,
        CUSTOMER_REQUEST,
        ORDER_CANCELLED,
        ITEM_NOT_RECEIVED,
        ITEM_DEFECTIVE,
        SUBSCRIPTION_CANCELLED,
        OTHER
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public static class LineItemDTO {

        @NotBlank(message = "Line item ID is required")
        @Size(max = 100)
        private String itemId;

        @NotBlank(message = "Line item name is required")
        @Size(max = 255)
        private String name;

        @NotNull(message = "Line item amount is required")
        @Valid
        private MoneyDTO amount;

        private int quantity;
    }
}
