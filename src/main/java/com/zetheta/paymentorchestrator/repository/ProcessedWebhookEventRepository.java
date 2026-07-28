package com.zetheta.paymentorchestrator.repository;

import com.zetheta.paymentorchestrator.entity.GatewayName;
import com.zetheta.paymentorchestrator.entity.ProcessedWebhookEvent;
import com.zetheta.paymentorchestrator.entity.WebhookEventType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProcessedWebhookEventRepository extends JpaRepository<ProcessedWebhookEvent, UUID> {

    // ── Deduplication ─────────────────────────────────────────────────────────

    Optional<ProcessedWebhookEvent> findByDeduplicationKey(String deduplicationKey);

    boolean existsByDeduplicationKey(String deduplicationKey);

    // ── By transaction ────────────────────────────────────────────────────────

    List<ProcessedWebhookEvent> findByTransactionIdOrderByCreatedAtAsc(UUID transactionId);

    List<ProcessedWebhookEvent> findByTransactionIdAndEventType(UUID transactionId, WebhookEventType eventType);

    // ── By gateway ────────────────────────────────────────────────────────────

    Page<ProcessedWebhookEvent> findByGateway(GatewayName gateway, Pageable pageable);

    List<ProcessedWebhookEvent> findByGatewayAndEventType(GatewayName gateway, WebhookEventType eventType);

    // ── By event type ─────────────────────────────────────────────────────────

    Page<ProcessedWebhookEvent> findByEventType(WebhookEventType eventType, Pageable pageable);

    // ── Processing queue ──────────────────────────────────────────────────────

    List<ProcessedWebhookEvent> findByProcessedFalseOrderByCreatedAtAsc();

    /**
     * Fetches unprocessed events that have not exceeded the max retry attempts,
     * ordered oldest-first for fair processing.
     */
    @Query("""
        SELECT w FROM ProcessedWebhookEvent w
        WHERE w.processed = false
        AND w.processingAttempts < :maxAttempts
        ORDER BY w.createdAt ASC
        """)
    List<ProcessedWebhookEvent> findRetryableUnprocessed(@Param("maxAttempts") int maxAttempts);

    /**
     * Finds events that have been attempted but keep failing,
     * used for dead-letter alerting.
     */
    @Query("""
        SELECT w FROM ProcessedWebhookEvent w
        WHERE w.processed = false
        AND w.processingAttempts >= :maxAttempts
        """)
    List<ProcessedWebhookEvent> findDeadLettered(@Param("maxAttempts") int maxAttempts);

    // ── Unlinked events ───────────────────────────────────────────────────────

    /**
     * Finds webhook events that arrived before their transaction was created
     * and are still not linked. The reconciliation job uses this to re-link them.
     */
    @Query("""
        SELECT w FROM ProcessedWebhookEvent w
        WHERE w.transaction IS NULL
        AND w.processed = false
        AND w.createdAt < :olderThan
        """)
    List<ProcessedWebhookEvent> findUnlinkedOlderThan(@Param("olderThan") Instant olderThan);

    // ── Time-range ────────────────────────────────────────────────────────────

    Page<ProcessedWebhookEvent> findByGatewayAndCreatedAtBetween(
            GatewayName gateway, Instant from, Instant to, Pageable pageable);
}
