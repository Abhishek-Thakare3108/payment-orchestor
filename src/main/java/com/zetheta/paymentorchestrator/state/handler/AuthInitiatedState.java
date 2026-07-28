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
public class AuthInitiatedState implements PaymentState {

    @Override
    public TransactionState getState() {
        return TransactionState.AUTH_INITIATED;
    }

    @Override
    public Set<TransitionEvent> supportedEvents() {
        return Set.of(
            TransitionEvent.AUTH_SUCCESS,
            TransitionEvent.AUTH_FAILURE,
            TransitionEvent.AUTH_TIMED_OUT
        );
    }

    @Override
    public TransitionResult handle(Transaction transaction, TransitionEvent event) {
        return switch (event) {
            case AUTH_SUCCESS -> TransitionResult.of(
                transaction.getId(),
                TransactionState.AUTH_INITIATED,
                TransactionState.AUTHORISED,
                event,
                PaymentStatus.AUTHORIZED,
                "Authorisation confirmed by gateway"
            );
            case AUTH_FAILURE -> TransitionResult.of(
                transaction.getId(),
                TransactionState.AUTH_INITIATED,
                TransactionState.AUTH_FAILED,
                event,
                PaymentStatus.FAILED,
                "Authorisation declined by gateway"
            );
            case AUTH_TIMED_OUT -> TransitionResult.of(
                transaction.getId(),
                TransactionState.AUTH_INITIATED,
                TransactionState.AUTH_TIMEOUT,
                event,
                PaymentStatus.FAILED,
                "Authorisation request timed out"
            );
            default -> throw new InvalidStateTransitionException(getState(), null, event, transaction.getId());
        };
    }
}
