package com.zetheta.paymentorchestrator.dto;

import com.zetheta.paymentorchestrator.entity.GatewayName;
import com.zetheta.paymentorchestrator.entity.WebhookEventType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class WebhookRequest {

    @NotNull
    private GatewayName gateway;

    @NotNull
    private WebhookEventType eventType;

    @NotBlank
    private String payload;

    private String signature;
}
