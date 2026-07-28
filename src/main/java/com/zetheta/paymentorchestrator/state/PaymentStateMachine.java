package com.zetheta.paymentorchestrator.state;

import com.zetheta.paymentorchestrator.audit.AuditEvent;
import com.zetheta.paymentorchestrator.audit.AuditService;
import com.zetheta.paymentorchestrator.entity.Transaction;
import com.zetheta.paymentorchestrator.entity.TransactionState;
import com.zetheta.paymentorchestrator.exception.InvalidStateTransitionException;
import com.zetheta.paymentorchestrator.repository.TransactionRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Slf4j
public class PaymentStateMachine {

    private final Map<TransactionState, PaymentState> handlers;
    private final TransactionRepository               transactionRepository;
    private final AuditService                        auditService;

    public PaymentStateMachine(List<PaymentState> handlerList,
                               TransactionRepository transactionRepository,
                               AuditService auditService) {
        this.handlers = handlerList.stream()
                .collect(Collectors.toMap(PaymentState::getState, Function.identity()));
        this.transactionRepository = transactionRepository;
        this.auditService          = auditService;
        log.info("PaymentStateMachine initialised with {} state handlers: {}",
                handlers.size(), handlers.keySet());
    }

    @Transactional
    public TransitionResult transition(UUID transactionId, TransitionEvent event) {
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new IllegalArgumentException("Transaction not found: " + transactionId));
        return transition(transaction, event);
    }

    @Transactional
    public TransitionResult transition(Transaction transaction, TransitionEvent event) {
        TransactionState previousInternalState  = transaction.getInternalState();
        var              previousExternalStatus = transaction.getStatus();

        guardTerminal(transaction, event);

        PaymentState     handler = resolveHandler(previousInternalState, event, transaction.getId());
        PaymentStateContext context = buildContext(transaction, handler);
        TransitionResult result  = context.transition(event);

        applyAndPersist(transaction, result);

        log.info("Transaction [{}] transitioned [{}] → [{}] via event [{}]",
                transaction.getId(), result.getPreviousState(), result.getNewState(), event);

        // Reload so the audit entry sees the committed state
        Transaction persisted = transactionRepository.findById(transaction.getId())
                .orElse(transaction);

        auditService.record(
                AuditEvent.stateTransition(
                        persisted,
                        previousInternalState,
                        result.getNewState(),
                        event,
                        previousExternalStatus,
                        result.getNewPaymentStatus(),
                        persisted.getSuccessfulGateway()
                )
        );

        return result;
    }

    public boolean canTransition(Transaction transaction, TransitionEvent event) {
        if (transaction.getInternalState().isTerminal()) return false;
        PaymentState handler = handlers.get(transaction.getInternalState());
        return handler != null && handler.supportedEvents().contains(event);
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    private void guardTerminal(Transaction transaction, TransitionEvent event) {
        if (transaction.getInternalState().isTerminal()) {
            throw new InvalidStateTransitionException(
                    transaction.getInternalState(), null, event, transaction.getId());
        }
    }

    private PaymentState resolveHandler(TransactionState state, TransitionEvent event, UUID id) {
        PaymentState handler = handlers.get(state);
        if (handler == null) {
            throw new InvalidStateTransitionException(state, null, event, id);
        }
        return handler;
    }

    private PaymentStateContext buildContext(Transaction transaction, PaymentState handler) {
        return new PaymentStateContext(transaction, handler) {
            @Override
            protected PaymentState resolveNextHandler(TransactionState nextState) {
                return handlers.getOrDefault(nextState, handler);
            }
        };
    }

    private void applyAndPersist(Transaction transaction, TransitionResult result) {
        transaction.setInternalState(result.getNewState());
        transaction.setStatus(result.getNewPaymentStatus());
        if (result.getNewState().isSuccessful()) {
            transaction.setProcessedAt(Instant.now());
        }
        transactionRepository.save(transaction);
    }
}
