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
public class CaptureFailedState implements PaymentState {

    @Override
    public TransactionState getState() {
        return TransactionState.CAPTURE_FAILED;
    }

    @Override
    public Set<TransitionEvent> supportedEvents() {
        return Set.of(
            TransitionEvent.RETRY_REQUESTED,
            TransitionEvent.RETRIES_EXHAUSTED
        );
    }

    @Override
    public TransitionResult handle(Transaction transaction, TransitionEvent event) {
        return switch (event) {
            case RETRY_REQUESTED -> TransitionResult.of(
                transaction.getId(),
                TransactionState.CAPTURE_FAILED,
                TransactionState.CAPTURE_INITIATED,
                event,
                PaymentStatus.PROCESSING,
                "Capture retry requested — attempt " + (transaction.getRetryCount() + 1)
            );
            case RETRIES_EXHAUSTED -> TransitionResult.of(
                transaction.getId(),
                TransactionState.CAPTURE_FAILED,
                TransactionState.FAILED,
                event,
                PaymentStatus.FAILED,
                "All capture retries exhausted"
            );
            default -> throw new InvalidStateTransitionException(getState(), null, event, transaction.getId());
        };
    }
}
