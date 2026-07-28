package com.zetheta.paymentorchestrator.state.handler;

import com.zetheta.paymentorchestrator.entity.PaymentStatus;
import com.zetheta.paymentorchestrator.entity.Transaction;
import com.zetheta.paymentorchestrator.entity.TransactionState;
import com.zetheta.paymentorchestrator.exception.InvalidStateTransitionException;
import com.zetheta.paymentorchestrator.state.PaymentState;
import com.zetheta.paymentorchestrator.state.TransitionEvent;
import com.zetheta.paymentorchestrator.state.TransitionResult;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class AuthTimeoutState implements PaymentState {

    @Override
    public TransactionState getState() {
        return TransactionState.AUTH_TIMEOUT;
    }

    @Override
    public Set<TransitionEvent> supportedEvents() {
        return Set.of(
            TransitionEvent.FAILOVER_ROUTE_SELECTED,
            TransitionEvent.RETRY_REQUESTED,
            TransitionEvent.RETRIES_EXHAUSTED
        );
    }

    @Override
    public TransitionResult handle(Transaction transaction, TransitionEvent event) {
        return switch (event) {
            case FAILOVER_ROUTE_SELECTED -> TransitionResult.of(
                transaction.getId(),
                TransactionState.AUTH_TIMEOUT,
                TransactionState.ROUTE_SELECTED,
                event,
                PaymentStatus.PROCESSING,
                "Failover gateway selected after auth timeout"
            );
            case RETRY_REQUESTED -> TransitionResult.of(
                transaction.getId(),
                TransactionState.AUTH_TIMEOUT,
                TransactionState.ROUTE_SELECTED,
                event,
                PaymentStatus.PROCESSING,
                "Retry requested after auth timeout — attempt " + (transaction.getRetryCount() + 1)
            );
            case RETRIES_EXHAUSTED -> TransitionResult.of(
                transaction.getId(),
                TransactionState.AUTH_TIMEOUT,
                TransactionState.FAILED,
                event,
                PaymentStatus.FAILED,
                "All retries exhausted after auth timeout"
            );
            default -> throw new InvalidStateTransitionException(getState(), null, event, transaction.getId());
        };
    }
}
