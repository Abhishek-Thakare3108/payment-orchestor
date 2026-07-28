package com.zetheta.paymentorchestrator.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(
    name = "idempotency_keys",
    indexes = {
        @Index(name = "idx_idempotency_key_value",       columnList = "keyValue",       unique = true),
        @Index(name = "idx_idempotency_transaction_id",  columnList = "transaction_id"),
        @Index(name = "idx_idempotency_expires_at",      columnList = "expiresAt")
    }
)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class IdempotencyKey extends BaseEntity {

    @Column(nullable = false, unique = true)
    private String keyValue;

    /**
     * Nullable until the transaction is created.
     * Set to non-null once processing begins.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "transaction_id")
    private Transaction transaction;

    /** SHA-256 hex digest of the canonical request body. Used to detect hash mismatches. */
    @Column(nullable = false, columnDefinition = "TEXT")
    private String requestHash;

    /** Serialised JSON of the cached PaymentResponseDTO returned on duplicate calls. */
    @Column(columnDefinition = "TEXT")
    private String cachedResponse;

    /** Tracks whether the in-flight request is still processing, succeeded, or failed. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private ProcessingStatus processingStatus = ProcessingStatus.IN_PROGRESS;

    @Column(nullable = false)
    private Instant expiresAt;

    public enum ProcessingStatus {
        /** Request is currently being processed — concurrent duplicates must wait or be rejected. */
        IN_PROGRESS,
        /** Request completed successfully — return cached response. */
        SUCCEEDED,
        /** Request failed — allow a retry with the same key and identical body. */
        FAILED
    }
}
