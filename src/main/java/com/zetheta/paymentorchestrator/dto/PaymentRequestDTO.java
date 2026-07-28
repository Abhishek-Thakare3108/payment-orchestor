package com.zetheta.paymentorchestrator.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.zetheta.paymentorchestrator.entity.GatewayName;
import com.zetheta.paymentorchestrator.entity.PaymentMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class PaymentRequestDTO {

    // ── Order identity ────────────────────────────────────────────────────────

    @NotBlank(message = "Order ID is required")
    @Size(max = 100, message = "Order ID must not exceed 100 characters")
    private String orderId;

    /**
     * Idempotency key supplied by the caller via the X-Idempotency-Key header.
     * Populated by the controller before passing to the service layer.
     * Not exposed in the request body — clients must send it as a header.
     */
    @NotBlank(message = "Idempotency key is required")
    @Size(max = 255, message = "Idempotency key must not exceed 255 characters")
    private String idempotencyKey;

    // ── Financial ─────────────────────────────────────────────────────────────

    @NotNull(message = "Payment amount is required")
    @Valid
    private MoneyDTO money;

    // ── Payment method ────────────────────────────────────────────────────────

    @NotNull(message = "Payment method is required")
    private PaymentMethod paymentMethod;

    /**
     * IMMEDIATE — charge now (default).
     * MANUAL    — authorise only; capture via a separate CaptureRequest.
     */
    @Builder.Default
    private CaptureMethod captureMethod = CaptureMethod.IMMEDIATE;

    // ── Customer ──────────────────────────────────────────────────────────────

    @Size(max = 100, message = "Customer ID must not exceed 100 characters")
    private String customerId;

    @Email(message = "Customer email must be a valid email address")
    @Size(max = 255, message = "Customer email must not exceed 255 characters")
    private String customerEmail;

    // ── Routing hint ──────────────────────────────────────────────────────────

    /**
     * Optional preferred gateway. The router will attempt this gateway first
     * but will still failover if it is unhealthy.
     */
    private GatewayName preferredGateway;

    // ── Descriptor ────────────────────────────────────────────────────────────

    @Size(max = 500, message = "Description must not exceed 500 characters")
    private String description;

    /**
     * Statement descriptor shown on the customer's bank statement.
     * Max 22 characters — Stripe/card network limit.
     */
    @Size(max = 22, message = "Statement descriptor must not exceed 22 characters")
    @Pattern(regexp = "^[a-zA-Z0-9 \\-_.]*$", message = "Statement descriptor contains invalid characters")
    private String statementDescriptor;

    // ── Return URLs (for redirect-based flows) ────────────────────────────────

    @Pattern(regexp = "^https?://.*", message = "Success URL must be a valid HTTP/HTTPS URL")
    private String successUrl;

    @Pattern(regexp = "^https?://.*", message = "Cancel URL must be a valid HTTP/HTTPS URL")
    private String cancelUrl;

    // ── Extensibility ─────────────────────────────────────────────────────────

    /**
     * Arbitrary key-value pairs stored alongside the transaction.
     * Useful for merchant-specific reference data (e.g. invoice ID, user segment).
     */
    @Size(max = 20, message = "Metadata must not exceed 20 entries")
    private Map<@Size(max = 50) String, @Size(max = 500) String> metadata;

    // ── Nested enum ───────────────────────────────────────────────────────────

    public enum CaptureMethod {
        IMMEDIATE,
        MANUAL
    }
}
