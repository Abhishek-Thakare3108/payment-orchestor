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
public class CaptureInitiatedState implements PaymentState {

    @Override
    public TransactionState getState() {
        return TransactionState.CAPTURE_INITIATED;
    }

    @Override
    public Set<TransitionEvent> supportedEvents() {
        return Set.of(
            TransitionEvent.CAPTURE_SUCCESS,
            TransitionEvent.PARTIAL_CAPTURE_SUCCESS,
            TransitionEvent.CAPTURE_FAILURE
        );
    }

    @Override
    public TransitionResult handle(Transaction transaction, TransitionEvent event) {
        return switch (event) {
            case CAPTURE_SUCCESS -> TransitionResult.of(
                transaction.getId(),
                TransactionState.CAPTURE_INITIATED,
                TransactionState.CAPTURED,
                event,
                PaymentStatus.CAPTURED,
                "Full capture confirmed by gateway"
            );
            case PARTIAL_CAPTURE_SUCCESS -> TransitionResult.of(
                transaction.getId(),
                TransactionState.CAPTURE_INITIATED,
                TransactionState.PARTIALLY_CAPTURED,
                event,
                PaymentStatus.PARTIALLY_REFUNDED,
                "Partial capture confirmed by gateway"
            );
            case CAPTURE_FAILURE -> TransitionResult.of(
                transaction.getId(),
                TransactionState.CAPTURE_INITIATED,
                TransactionState.CAPTURE_FAILED,
                event,
                PaymentStatus.FAILED,
                "Capture request failed at gateway"
            );
            default -> throw new InvalidStateTransitionException(getState(), null, event, transaction.getId());
        };
    }
}
