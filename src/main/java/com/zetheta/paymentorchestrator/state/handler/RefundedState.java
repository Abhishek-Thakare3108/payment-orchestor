package com.zetheta.paymentorchestrator.state.handler;

import com.zetheta.paymentorchestrator.entity.Transaction;
import com.zetheta.paymentorchestrator.entity.TransactionState;
import com.zetheta.paymentorchestrator.exception.InvalidStateTransitionException;
import com.zetheta.paymentorchestrator.state.PaymentState;
import com.zetheta.paymentorchestrator.state.TransitionEvent;
import com.zetheta.paymentorchestrator.state.TransitionResult;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class RefundedState implements PaymentState {

    @Override
    public TransactionState getState() {
        return TransactionState.REFUNDED;
    }

    @Override
    public Set<TransitionEvent> supportedEvents() {
        return Set.of();
    }

    @Override
    public TransitionResult handle(Transaction transaction, TransitionEvent event) {
        throw new InvalidStateTransitionException(getState(), null, event, transaction.getId());
    }
}
