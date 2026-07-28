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
public class PartiallyCapturedState implements PaymentState {

    @Override
    public TransactionState getState() {
        return TransactionState.PARTIALLY_CAPTURED;
    }

    @Override
    public Set<TransitionEvent> supportedEvents() {
        return Set.of(
            TransitionEvent.CAPTURE_REQUESTED,
            TransitionEvent.REFUND_REQUESTED,
            TransitionEvent.CAPTURE_FAILURE
        );
    }

    @Override
    public TransitionResult handle(Transaction transaction, TransitionEvent event) {
        return switch (event) {
            case CAPTURE_REQUESTED -> TransitionResult.of(
                transaction.getId(),
                TransactionState.PARTIALLY_CAPTURED,
                TransactionState.CAPTURE_INITIATED,
                event,
                PaymentStatus.PROCESSING,
                "Additional capture requested for partially captured transaction"
            );
            case REFUND_REQUESTED -> TransitionResult.of(
                transaction.getId(),
                TransactionState.PARTIALLY_CAPTURED,
                TransactionState.REFUND_INITIATED,
                event,
                PaymentStatus.REFUND_PENDING,
                "Refund initiated on partially captured transaction"
            );
            case CAPTURE_FAILURE -> TransitionResult.of(
                transaction.getId(),
                TransactionState.PARTIALLY_CAPTURED,
                TransactionState.CAPTURE_FAILED,
                event,
                PaymentStatus.FAILED,
                "Remaining capture failed — partial capture stands"
            );
            default -> throw new InvalidStateTransitionException(getState(), null, event, transaction.getId());
        };
    }
}
