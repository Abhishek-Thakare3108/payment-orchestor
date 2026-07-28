package com.zetheta.paymentorchestrator.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "webhook_events", indexes = {
    @Index(name = "idx_webhook_payment_id", columnList = "paymentId"),
    @Index(name = "idx_webhook_processed", columnList = "processed")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class WebhookEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private GatewayType gateway;

    private UUID paymentId;

    @Column(nullable = false)
    private String eventType;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String rawPayload;

    @Column(nullable = false)
    private boolean processed;

    private String processingError;

    @CreationTimestamp
    @Column(updatable = false)
    private Instant receivedAt;

    private Instant processedAt;
}
