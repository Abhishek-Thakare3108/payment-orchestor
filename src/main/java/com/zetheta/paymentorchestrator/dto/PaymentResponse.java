package com.zetheta.paymentorchestrator.dto;

import com.zetheta.paymentorchestrator.entity.GatewayType;
import com.zetheta.paymentorchestrator.entity.PaymentMethod;
import com.zetheta.paymentorchestrator.entity.PaymentStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class PaymentResponse {

    private UUID id;
    private String orderId;
    private BigDecimal amount;
    private String currency;
    private PaymentStatus status;
    private PaymentMethod paymentMethod;
    private GatewayType gateway;
    private String gatewayTransactionId;
    private String failureReason;
    private int retryCount;
    private Instant createdAt;
    private Instant updatedAt;
    private Instant processedAt;
}
