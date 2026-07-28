package com.zetheta.paymentorchestrator.repository;

import com.zetheta.paymentorchestrator.entity.GatewayName;
import com.zetheta.paymentorchestrator.entity.PaymentMethod;
import com.zetheta.paymentorchestrator.entity.PaymentStatus;
import com.zetheta.paymentorchestrator.entity.Transaction;
import com.zetheta.paymentorchestrator.entity.TransactionState;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, UUID> {

    // ── Unique lookups ────────────────────────────────────────────────────────

    Optional<Transaction> findByOrderId(String orderId);

    Optional<Transaction> findByIdempotencyKey(String idempotencyKey);

    Optional<Transaction> findByGatewayTransactionId(String gatewayTransactionId);

    boolean existsByOrderId(String orderId);

    boolean existsByIdempotencyKey(String idempotencyKey);

    // ── Status / state filters ────────────────────────────────────────────────

    Page<Transaction> findByStatus(PaymentStatus status, Pageable pageable);

    Page<Transaction> findByInternalState(TransactionState internalState, Pageable pageable);

    List<Transaction> findByStatusIn(List<PaymentStatus> statuses);

    // ── Gateway filters ───────────────────────────────────────────────────────

    Page<Transaction> findBySuccessfulGateway(GatewayName gateway, Pageable pageable);

    Page<Transaction> findBySuccessfulGatewayAndStatus(GatewayName gateway, PaymentStatus status, Pageable pageable);

    // ── Customer filters ──────────────────────────────────────────────────────

    Page<Transaction> findByCustomerId(String customerId, Pageable pageable);

    Page<Transaction> findByCustomerEmail(String customerEmail, Pageable pageable);

    // ── Payment method ────────────────────────────────────────────────────────

    Page<Transaction> findByPaymentMethod(PaymentMethod paymentMethod, Pageable pageable);

    // ── Time-range queries ────────────────────────────────────────────────────

    List<Transaction> findByCreatedAtBetween(Instant from, Instant to);

    Page<Transaction> findByCreatedAtBetween(Instant from, Instant to, Pageable pageable);

    // ── Reconciliation queries ────────────────────────────────────────────────

    /**
     * Finds transactions stuck in a processing state past a given threshold.
     * Used by the reconciliation scheduler to detect and remediate stale records.
     */
    @Query("""
        SELECT t FROM Transaction t
        WHERE t.internalState IN :states
        AND t.updatedAt < :staleThreshold
        """)
    List<Transaction> findStaleByInternalStates(
            @Param("states") List<TransactionState> states,
            @Param("staleThreshold") Instant staleThreshold);

    /**
     * Finds failed transactions eligible for retry within the retry count limit.
     */
    @Query("""
        SELECT t FROM Transaction t
        WHERE t.status = :status
        AND t.retryCount < :maxRetries
        ORDER BY t.updatedAt ASC
        """)
    List<Transaction> findRetryableByStatus(
            @Param("status") PaymentStatus status,
            @Param("maxRetries") int maxRetries);

    /**
     * Finds transactions that have passed their expiry time and are not yet terminal.
     */
    @Query("""
        SELECT t FROM Transaction t
        WHERE t.expiresAt IS NOT NULL
        AND t.expiresAt < :now
        AND t.status NOT IN :terminalStatuses
        """)
    List<Transaction> findExpired(
            @Param("now") Instant now,
            @Param("terminalStatuses") List<PaymentStatus> terminalStatuses);

    // ── Bulk state update ─────────────────────────────────────────────────────

    @Modifying
    @Query("""
        UPDATE Transaction t
        SET t.status = :newStatus, t.internalState = :newState, t.updatedAt = :now
        WHERE t.id = :id
        """)
    int updateStatusAndState(
            @Param("id") UUID id,
            @Param("newStatus") PaymentStatus newStatus,
            @Param("newState") TransactionState newState,
            @Param("now") Instant now);
}
