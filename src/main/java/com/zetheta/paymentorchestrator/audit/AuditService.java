package com.zetheta.paymentorchestrator.audit;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zetheta.paymentorchestrator.entity.AuditLog;
import com.zetheta.paymentorchestrator.entity.GatewayName;
import com.zetheta.paymentorchestrator.entity.PaymentStatus;
import com.zetheta.paymentorchestrator.entity.Transaction;
import com.zetheta.paymentorchestrator.entity.TransactionState;
import com.zetheta.paymentorchestrator.repository.AuditLogRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@Slf4j
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final ObjectMapper       objectMapper;

    public AuditService(AuditLogRepository auditLogRepository, ObjectMapper objectMapper) {
        this.auditLogRepository = auditLogRepository;
        this.objectMapper       = objectMapper;
    }

    // ── Write ─────────────────────────────────────────────────────────────────

    /**
     * Persists an audit entry asynchronously so it never blocks the calling thread.
     * The @Async annotation requires @EnableAsync on a @Configuration class.
     *
     * Uses a dedicated transaction so the audit write is committed independently —
     * an audit entry is created even if the caller's transaction later rolls back.
     */
    @Async
    @Transactional
    public void record(AuditEvent event) {
        try {
            AuditLog entry = AuditLog.builder()
                    .transaction(event.getTransaction())
                    .action(event.getAction())
                    .fromState(event.getFromState())
                    .toState(event.getToState())
                    .transitionEvent(event.getTransitionEvent() != null
                            ? event.getTransitionEvent().name() : null)
                    .fromStatus(event.getFromStatus())
                    .toStatus(event.getToStatus())
                    .gateway(event.getGateway())
                    .gatewayResponse(event.getGatewayResponse())
                    .performedBy(event.getPerformedBy())
                    .metadata(event.getMetadata())
                    .correlationId(event.getCorrelationId())
                    .build();

            auditLogRepository.save(entry);

            log.debug("Audit recorded: txn={} action={} [{}→{}] via {}",
                    event.getTransaction().getId(),
                    event.getAction(),
                    event.getFromState(),
                    event.getToState(),
                    event.getTransitionEvent());

        } catch (Exception e) {
            // Audit must never crash the caller — log and swallow
            log.error("Failed to persist audit log for txn={} action={}: {}",
                    event.getTransaction().getId(), event.getAction(), e.getMessage(), e);
        }
    }

    /**
     * Convenience overload for callers that need to attach arbitrary metadata as a Map.
     */
    @Async
    @Transactional
    public void record(AuditEvent event, Map<String, Object> metadataMap) {
        AuditEvent enriched = AuditEvent.builder()
                .transaction(event.getTransaction())
                .action(event.getAction())
                .performedBy(event.getPerformedBy())
                .fromState(event.getFromState())
                .toState(event.getToState())
                .transitionEvent(event.getTransitionEvent())
                .fromStatus(event.getFromStatus())
                .toStatus(event.getToStatus())
                .gateway(event.getGateway())
                .gatewayResponse(event.getGatewayResponse())
                .metadata(toJson(metadataMap))
                .correlationId(event.getCorrelationId())
                .build();
        record(enriched);
    }

    // ── Read ──────────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<AuditLog> getAuditTrail(UUID transactionId) {
        return auditLogRepository.findByTransactionIdOrderByCreatedAtAsc(transactionId);
    }

    @Transactional(readOnly = true)
    public Page<AuditLog> getAuditTrailPaged(UUID transactionId, Pageable pageable) {
        return auditLogRepository.findByTransactionId(transactionId, pageable);
    }

    @Transactional(readOnly = true)
    public List<AuditLog> getStateTransitions(UUID transactionId) {
        return auditLogRepository.findByTransactionIdAndAction(transactionId, "STATE_TRANSITION");
    }

    @Transactional(readOnly = true)
    public List<AuditLog> getByGateway(GatewayName gateway) {
        return auditLogRepository.findByGateway(gateway);
    }

    @Transactional(readOnly = true)
    public List<AuditLog> getByCorrelationId(String correlationId) {
        return auditLogRepository.findByCorrelationId(correlationId);
    }

    @Transactional(readOnly = true)
    public List<AuditLog> getByTimeRange(UUID transactionId, Instant from, Instant to) {
        return auditLogRepository.findByTransactionIdAndCreatedAtBetween(transactionId, from, to);
    }

    @Transactional(readOnly = true)
    public List<AuditLog> getByToState(UUID transactionId, TransactionState toState) {
        return auditLogRepository.findByTransactionIdAndToState(transactionId, toState);
    }

    @Transactional(readOnly = true)
    public List<AuditLog> getByPerformedBy(String performedBy) {
        return auditLogRepository.findByPerformedBy(performedBy);
    }

    // ── Helper ────────────────────────────────────────────────────────────────

    private String toJson(Object value) {
        if (value == null) return null;
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            return value.toString();
        }
    }
}
