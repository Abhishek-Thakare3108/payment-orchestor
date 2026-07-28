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
public class CapturedState implements PaymentState {

    @Override
    public TransactionState getState() {
        return TransactionState.CAPTURED;
    }

    @Override
    public Set<TransitionEvent> supportedEvents() {
        return Set.of(
            TransitionEvent.SETTLEMENT_CONFIRMED,
            TransitionEvent.REFUND_REQUESTED
        );
    }

    @Override
    public TransitionResult handle(Transaction transaction, TransitionEvent event) {
        return switch (event) {
            case SETTLEMENT_CONFIRMED -> TransitionResult.of(
                transaction.getId(),
                TransactionState.CAPTURED,
                TransactionState.SETTLED,
                event,
                PaymentStatus.SUCCESS,
                "Funds settled into merchant account"
            );
            case REFUND_REQUESTED -> TransitionResult.of(
                transaction.getId(),
                TransactionState.CAPTURED,
                TransactionState.REFUND_INITIATED,
                event,
                PaymentStatus.REFUND_PENDING,
                "Refund initiated on captured transaction"
            );
            default -> throw new InvalidStateTransitionException(getState(), null, event, transaction.getId());
        };
    }
}
