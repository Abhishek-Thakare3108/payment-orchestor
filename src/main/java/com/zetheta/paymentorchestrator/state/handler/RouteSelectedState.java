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
public class RouteSelectedState implements PaymentState {

    @Override
    public TransactionState getState() {
        return TransactionState.ROUTE_SELECTED;
    }

    @Override
    public Set<TransitionEvent> supportedEvents() {
        return Set.of(TransitionEvent.AUTH_REQUESTED);
    }

    @Override
    public TransitionResult handle(Transaction transaction, TransitionEvent event) {
        if (event == TransitionEvent.AUTH_REQUESTED) {
            return TransitionResult.of(
                transaction.getId(),
                TransactionState.ROUTE_SELECTED,
                TransactionState.AUTH_INITIATED,
                event,
                PaymentStatus.PROCESSING,
                "Auth request dispatched to gateway: " + transaction.getSuccessfulGateway()
            );
        }
        throw new InvalidStateTransitionException(getState(), null, event, transaction.getId());
    }
}
