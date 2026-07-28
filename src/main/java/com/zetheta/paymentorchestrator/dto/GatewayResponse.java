package com.zetheta.paymentorchestrator.dto;

import com.zetheta.paymentorchestrator.entity.PaymentStatus;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class GatewayResponse {

    private boolean success;
    private PaymentStatus status;
    private String transactionId;
    private String referenceId;
    private String rawResponse;
    private String errorCode;
    private String errorMessage;
    private boolean retryable;
}
