package com.zetheta.paymentorchestrator.repository;

import com.zetheta.paymentorchestrator.entity.AuditLog;
import com.zetheta.paymentorchestrator.entity.GatewayName;
import com.zetheta.paymentorchestrator.entity.PaymentStatus;
import com.zetheta.paymentorchestrator.entity.TransactionState;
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
public interface AuditLogRepository extends JpaRepository<AuditLog, UUID> {

    // ── By transaction ────────────────────────────────────────────────────────

    List<AuditLog> findByTransactionIdOrderByCreatedAtAsc(UUID transactionId);

    Page<AuditLog> findByTransactionId(UUID transactionId, Pageable pageable);

    // ── By action ─────────────────────────────────────────────────────────────

    List<AuditLog> findByTransactionIdAndAction(UUID transactionId, String action);

    List<AuditLog> findByAction(String action);

    // ── By internal FSM state ─────────────────────────────────────────────────

    List<AuditLog> findByTransactionIdAndToState(UUID transactionId, TransactionState toState);

    List<AuditLog> findByFromStateAndToState(TransactionState fromState, TransactionState toState);

    List<AuditLog> findByTransitionEvent(String transitionEvent);

    // ── By external status ────────────────────────────────────────────────────

    List<AuditLog> findByTransactionIdAndToStatus(UUID transactionId, PaymentStatus toStatus);

    List<AuditLog> findByFromStatusAndToStatus(PaymentStatus fromStatus, PaymentStatus toStatus);

    // ── By gateway ────────────────────────────────────────────────────────────

    List<AuditLog> findByGateway(GatewayName gateway);

    Page<AuditLog> findByGateway(GatewayName gateway, Pageable pageable);

    // ── By performer ─────────────────────────────────────────────────────────

    List<AuditLog> findByPerformedBy(String performedBy);

    // ── By correlation ID ─────────────────────────────────────────────────────

    List<AuditLog> findByCorrelationId(String correlationId);

    Optional<AuditLog> findFirstByTransactionIdAndActionOrderByCreatedAtDesc(
            UUID transactionId, String action);

    // ── Time-range ────────────────────────────────────────────────────────────

    @Query("""
        SELECT a FROM AuditLog a
        WHERE a.transaction.id = :transactionId
        AND a.createdAt BETWEEN :from AND :to
        ORDER BY a.createdAt ASC
        """)
    List<AuditLog> findByTransactionIdAndCreatedAtBetween(
            @Param("transactionId") UUID transactionId,
            @Param("from") Instant from,
            @Param("to") Instant to);

    // ── Failure analysis ──────────────────────────────────────────────────────

    @Query("""
        SELECT a FROM AuditLog a
        WHERE a.toState IN :failureStates
        AND a.createdAt >= :since
        ORDER BY a.createdAt DESC
        """)
    List<AuditLog> findFailuresSince(
            @Param("failureStates") List<TransactionState> failureStates,
            @Param("since") Instant since);

    @Query("""
        SELECT a.gateway, COUNT(a) FROM AuditLog a
        WHERE a.action = 'STATE_TRANSITION'
        AND a.toState = :state
        AND a.createdAt >= :since
        GROUP BY a.gateway
        """)
    List<Object[]> countTransitionsByGatewaySince(
            @Param("state") TransactionState state,
            @Param("since") Instant since);
}
