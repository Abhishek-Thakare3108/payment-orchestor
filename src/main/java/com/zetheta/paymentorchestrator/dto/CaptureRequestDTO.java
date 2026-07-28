package com.zetheta.paymentorchestrator.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class CaptureRequestDTO {

    /**
     * Idempotency key for this capture operation.
     * Distinct from the original payment idempotency key.
     * Populated from the X-Idempotency-Key request header by the controller.
     */
    @NotBlank(message = "Idempotency key is required")
    @Size(max = 255, message = "Idempotency key must not exceed 255 characters")
    private String idempotencyKey;

    /**
     * Amount to capture. If null, the full authorised amount is captured.
     * Must not exceed the original authorised amount.
     * Some gateways (e.g. Stripe) support partial capture; others do not.
     */
    @Valid
    private MoneyDTO captureAmount;

    /**
     * Optional reason for a partial capture
     * (e.g. "Item out of stock — partial order fulfilled").
     */
    @Size(max = 500, message = "Reason must not exceed 500 characters")
    private String reason;
}
