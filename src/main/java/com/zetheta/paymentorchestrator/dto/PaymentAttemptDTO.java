package com.zetheta.paymentorchestrator.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.zetheta.paymentorchestrator.entity.AttemptStatus;
import com.zetheta.paymentorchestrator.entity.GatewayName;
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
public class PaymentAttemptDTO {

    private UUID attemptId;

    private int attemptNumber;

    private GatewayName gateway;

    private AttemptStatus status;

    private BigDecimal amount;

    private String currency;

    private String gatewayTransactionId;

    private String gatewayReferenceId;

    private String errorCode;

    private String errorMessage;

    private boolean retryable;

    private Instant sentAt;

    private Instant respondedAt;

    private Long latencyMs;

    private Instant createdAt;
}
