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
public class AuthorisedState implements PaymentState {

    @Override
    public TransactionState getState() {
        return TransactionState.AUTHORISED;
    }

    @Override
    public Set<TransitionEvent> supportedEvents() {
        return Set.of(
            TransitionEvent.CAPTURE_REQUESTED,
            TransitionEvent.REFUND_REQUESTED,
            TransitionEvent.RETRIES_EXHAUSTED
        );
    }

    @Override
    public TransitionResult handle(Transaction transaction, TransitionEvent event) {
        return switch (event) {
            case CAPTURE_REQUESTED -> TransitionResult.of(
                transaction.getId(),
                TransactionState.AUTHORISED,
                TransactionState.CAPTURE_INITIATED,
                event,
                PaymentStatus.PROCESSING,
                "Capture request dispatched for authorised transaction"
            );
            case REFUND_REQUESTED -> TransitionResult.of(
                transaction.getId(),
                TransactionState.AUTHORISED,
                TransactionState.REFUND_INITIATED,
                event,
                PaymentStatus.REFUND_PENDING,
                "Void/refund initiated on authorised (uncaptured) transaction"
            );
            case RETRIES_EXHAUSTED -> TransitionResult.of(
                transaction.getId(),
                TransactionState.AUTHORISED,
                TransactionState.FAILED,
                event,
                PaymentStatus.FAILED,
                "Authorised transaction voided — retries exhausted"
            );
            default -> throw new InvalidStateTransitionException(getState(), null, event, transaction.getId());
        };
    }
}
