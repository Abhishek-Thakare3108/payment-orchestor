package com.zetheta.paymentorchestrator.repository;

import com.zetheta.paymentorchestrator.entity.AttemptStatus;
import com.zetheta.paymentorchestrator.entity.GatewayName;
import com.zetheta.paymentorchestrator.entity.PaymentAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PaymentAttemptRepository extends JpaRepository<PaymentAttempt, UUID> {

    // ── By transaction ────────────────────────────────────────────────────────

    List<PaymentAttempt> findByTransactionIdOrderByAttemptNumberAsc(UUID transactionId);

    List<PaymentAttempt> findByTransactionIdAndStatus(UUID transactionId, AttemptStatus status);

    Optional<PaymentAttempt> findByTransactionIdAndAttemptNumber(UUID transactionId, int attemptNumber);

    int countByTransactionId(UUID transactionId);

    // ── By gateway ────────────────────────────────────────────────────────────

    List<PaymentAttempt> findByGateway(GatewayName gateway);

    List<PaymentAttempt> findByGatewayAndStatus(GatewayName gateway, AttemptStatus status);

    // ── By status ─────────────────────────────────────────────────────────────

    List<PaymentAttempt> findByStatus(AttemptStatus status);

    List<PaymentAttempt> findByStatusAndRetryableTrue(AttemptStatus status);

    // ── By gateway reference ──────────────────────────────────────────────────

    Optional<PaymentAttempt> findByGatewayTransactionId(String gatewayTransactionId);

    Optional<PaymentAttempt> findByGatewayReferenceId(String gatewayReferenceId);

    // ── Latest attempt per transaction ────────────────────────────────────────

    @Query("""
        SELECT a FROM PaymentAttempt a
        WHERE a.transaction.id = :transactionId
        ORDER BY a.attemptNumber DESC
        LIMIT 1
        """)
    Optional<PaymentAttempt> findLatestByTransactionId(@Param("transactionId") UUID transactionId);

    // ── Successful attempt ────────────────────────────────────────────────────

    @Query("""
        SELECT a FROM PaymentAttempt a
        WHERE a.transaction.id = :transactionId
        AND a.status = com.zetheta.paymentorchestrator.entity.AttemptStatus.SUCCESS
        ORDER BY a.attemptNumber ASC
        LIMIT 1
        """)
    Optional<PaymentAttempt> findSuccessfulAttemptByTransactionId(@Param("transactionId") UUID transactionId);

    // ── Latency analytics ─────────────────────────────────────────────────────

    @Query("""
        SELECT AVG(a.latencyMs) FROM PaymentAttempt a
        WHERE a.gateway = :gateway
        AND a.sentAt >= :since
        AND a.latencyMs IS NOT NULL
        """)
    Optional<Double> findAvgLatencyByGatewaySince(
            @Param("gateway") GatewayName gateway,
            @Param("since") Instant since);

    @Query("""
        SELECT COUNT(a) FROM PaymentAttempt a
        WHERE a.gateway = :gateway
        AND a.status = :status
        AND a.sentAt >= :since
        """)
    long countByGatewayAndStatusSince(
            @Param("gateway") GatewayName gateway,
            @Param("status") AttemptStatus status,
            @Param("since") Instant since);
}
