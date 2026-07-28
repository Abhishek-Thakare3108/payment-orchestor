package com.zetheta.paymentorchestrator.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(
    name = "processed_webhook_events",
    indexes = {
        @Index(name = "idx_webhook_dedup_key",      columnList = "deduplicationKey", unique = true),
        @Index(name = "idx_webhook_transaction_id", columnList = "transaction_id"),
        @Index(name = "idx_webhook_gateway",        columnList = "gateway"),
        @Index(name = "idx_webhook_processed",      columnList = "processed")
    }
)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ProcessedWebhookEvent extends BaseEntity {

    // ── Source ────────────────────────────────────────────────────────────────

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private GatewayName gateway;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private WebhookEventType eventType;

    /**
     * Gateway-assigned event ID used for deduplication.
     * Unique constraint prevents double-processing the same event.
     */
    @Column(nullable = false, unique = true)
    private String deduplicationKey;

    // ── Payload ───────────────────────────────────────────────────────────────

    @Column(nullable = false, columnDefinition = "TEXT")
    private String rawPayload;

    /** HMAC signature header value sent by the gateway. */
    private String signature;

    // ── Linked transaction (nullable — event may arrive before transaction) ───

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "transaction_id")
    private Transaction transaction;

    // ── Processing state ──────────────────────────────────────────────────────

    @Column(nullable = false)
    private boolean processed;

    private int processingAttempts;

    @Column(columnDefinition = "TEXT")
    private String processingError;

    private Instant processedAt;
}
