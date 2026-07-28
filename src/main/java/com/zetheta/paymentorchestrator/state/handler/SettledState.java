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
public class SettledState implements PaymentState {

    @Override
    public TransactionState getState() {
        return TransactionState.SETTLED;
    }

    @Override
    public Set<TransitionEvent> supportedEvents() {
        return Set.of(TransitionEvent.REFUND_REQUESTED);
    }

    @Override
    public TransitionResult handle(Transaction transaction, TransitionEvent event) {
        if (event == TransitionEvent.REFUND_REQUESTED) {
            return TransitionResult.of(
                transaction.getId(),
                TransactionState.SETTLED,
                TransactionState.REFUND_INITIATED,
                event,
                PaymentStatus.REFUND_PENDING,
                "Refund initiated on settled transaction"
            );
        }
        throw new InvalidStateTransitionException(getState(), null, event, transaction.getId());
    }
}
