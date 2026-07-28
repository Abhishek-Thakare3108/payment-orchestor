package com.zetheta.paymentorchestrator.dto;

import com.zetheta.paymentorchestrator.entity.PaymentMethod;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class PaymentRequest {

    @NotBlank
    private String orderId;

    @NotNull
    @DecimalMin(value = "0.01")
    @Digits(integer = 15, fraction = 4)
    private BigDecimal amount;

    @NotBlank
    @Size(min = 3, max = 3)
    private String currency;

    @NotNull
    private PaymentMethod paymentMethod;

    private String customerId;

    private String description;

    @NotBlank
    private String idempotencyKey;
}
