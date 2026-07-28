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
public class RefundInitiatedState implements PaymentState {

    @Override
    public TransactionState getState() {
        return TransactionState.REFUND_INITIATED;
    }

    @Override
    public Set<TransitionEvent> supportedEvents() {
        return Set.of(
            TransitionEvent.REFUND_SUCCESS,
            TransitionEvent.REFUND_FAILURE
        );
    }

    @Override
    public TransitionResult handle(Transaction transaction, TransitionEvent event) {
        return switch (event) {
            case REFUND_SUCCESS -> TransitionResult.of(
                transaction.getId(),
                TransactionState.REFUND_INITIATED,
                TransactionState.REFUNDED,
                event,
                PaymentStatus.REFUNDED,
                "Refund confirmed by gateway"
            );
            case REFUND_FAILURE -> TransitionResult.of(
                transaction.getId(),
                TransactionState.REFUND_INITIATED,
                TransactionState.FAILED,
                event,
                PaymentStatus.FAILED,
                "Refund failed at gateway"
            );
            default -> throw new InvalidStateTransitionException(getState(), null, event, transaction.getId());
        };
    }
}
