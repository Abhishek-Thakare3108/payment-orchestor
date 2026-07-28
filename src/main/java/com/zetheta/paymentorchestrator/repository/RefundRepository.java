package com.zetheta.paymentorchestrator.repository;

import com.zetheta.paymentorchestrator.entity.GatewayName;
import com.zetheta.paymentorchestrator.entity.Refund;
import com.zetheta.paymentorchestrator.entity.RefundStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RefundRepository extends JpaRepository<Refund, UUID> {

    // ── By transaction ────────────────────────────────────────────────────────

    List<Refund> findByTransactionIdOrderByCreatedAtAsc(UUID transactionId);

    List<Refund> findByTransactionIdAndStatus(UUID transactionId, RefundStatus status);

    int countByTransactionId(UUID transactionId);

    // ── By payment attempt ────────────────────────────────────────────────────

    List<Refund> findByPaymentAttemptId(UUID paymentAttemptId);

    // ── By status ─────────────────────────────────────────────────────────────

    Page<Refund> findByStatus(RefundStatus status, Pageable pageable);

    List<Refund> findByStatusIn(List<RefundStatus> statuses);

    // ── By gateway ────────────────────────────────────────────────────────────

    List<Refund> findByGateway(GatewayName gateway);

    List<Refund> findByGatewayAndStatus(GatewayName gateway, RefundStatus status);

    // ── By gateway reference ──────────────────────────────────────────────────

    Optional<Refund> findByGatewayRefundId(String gatewayRefundId);

    boolean existsByGatewayRefundId(String gatewayRefundId);

    // ── Financial aggregation ─────────────────────────────────────────────────

    /**
     * Returns the total amount already refunded for a transaction
     * across all successful and partially-refunded refunds.
     * Used to enforce refund amount limits.
     */
    @Query("""
        SELECT COALESCE(SUM(r.amount), 0) FROM Refund r
        WHERE r.transaction.id = :transactionId
        AND r.status IN (
            com.zetheta.paymentorchestrator.entity.RefundStatus.SUCCESS,
            com.zetheta.paymentorchestrator.entity.RefundStatus.PARTIALLY_REFUNDED
        )
        """)
    BigDecimal sumRefundedAmountByTransactionId(@Param("transactionId") UUID transactionId);

    // ── Pending approval queue ────────────────────────────────────────────────

    @Query("""
        SELECT r FROM Refund r
        WHERE r.status = com.zetheta.paymentorchestrator.entity.RefundStatus.PENDING_APPROVAL
        ORDER BY r.createdAt ASC
        """)
    List<Refund> findPendingApproval();

    // ── Stale processing refunds ──────────────────────────────────────────────

    @Query("""
        SELECT r FROM Refund r
        WHERE r.status = com.zetheta.paymentorchestrator.entity.RefundStatus.PROCESSING
        AND r.updatedAt < :staleThreshold
        """)
    List<Refund> findStaleProcessing(@Param("staleThreshold") Instant staleThreshold);

    // ── Time-range ────────────────────────────────────────────────────────────

    Page<Refund> findByCreatedAtBetween(Instant from, Instant to, Pageable pageable);
}
