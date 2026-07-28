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
public class CreatedState implements PaymentState {

    @Override
    public TransactionState getState() {
        return TransactionState.CREATED;
    }

    @Override
    public Set<TransitionEvent> supportedEvents() {
        return Set.of(TransitionEvent.GATEWAY_ROUTE_SELECTED);
    }

    @Override
    public TransitionResult handle(Transaction transaction, TransitionEvent event) {
        if (event == TransitionEvent.GATEWAY_ROUTE_SELECTED) {
            return TransitionResult.of(
                transaction.getId(),
                TransactionState.CREATED,
                TransactionState.ROUTE_SELECTED,
                event,
                PaymentStatus.PENDING,
                "Gateway route selected for transaction"
            );
        }
        throw new InvalidStateTransitionException(getState(), null, event, transaction.getId());
    }
}
