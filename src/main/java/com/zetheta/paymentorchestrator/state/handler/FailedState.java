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
public class FailedState implements PaymentState {

    @Override
    public TransactionState getState() {
        return TransactionState.FAILED;
    }

    @Override
    public Set<TransitionEvent> supportedEvents() {
        return Set.of(TransitionEvent.RETRY_REQUESTED);
    }

    @Override
    public TransitionResult handle(Transaction transaction, TransitionEvent event) {
        if (event == TransitionEvent.RETRY_REQUESTED) {
            return TransitionResult.of(
                transaction.getId(),
                TransactionState.FAILED,
                TransactionState.ROUTE_SELECTED,
                event,
                PaymentStatus.PROCESSING,
                "External retry requested — re-entering routing"
            );
        }
        throw new InvalidStateTransitionException(getState(), null, event, transaction.getId());
    }
}
