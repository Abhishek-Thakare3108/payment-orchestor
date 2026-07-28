package com.zetheta.paymentorchestrator.state;

import com.zetheta.paymentorchestrator.entity.Transaction;
import com.zetheta.paymentorchestrator.entity.TransactionState;
import com.zetheta.paymentorchestrator.exception.InvalidStateTransitionException;
import lombok.Getter;

/**
 * Context object in the State Pattern.
 * Wraps the current transaction and the active PaymentState handler.
 * The PaymentStateMachine creates one of these per transition call.
 */
@Getter
public class PaymentStateContext {

    private final Transaction   transaction;
    private       PaymentState  currentHandler;

    public PaymentStateContext(Transaction transaction, PaymentState currentHandler) {
        this.transaction    = transaction;
        this.currentHandler = currentHandler;
    }

    /**
     * Delegates the event to the current state handler.
     * Guards against events not supported by the current state before delegating.
     */
    public TransitionResult transition(TransitionEvent event) {
        if (!currentHandler.supportedEvents().contains(event)) {
            throw new InvalidStateTransitionException(
                currentHandler.getState(),
                null,
                event,
                transaction.getId()
            );
        }
        TransitionResult result = currentHandler.handle(transaction, event);
        currentHandler = resolveNextHandler(result.getNewState());
        return result;
    }

    public TransactionState currentState() {
        return currentHandler.getState();
    }

    /**
     * Placeholder — the state machine injects the resolved handler after each transition.
     * Overridden by PaymentStateMachine.transition() which has the full handler map.
     */
    protected PaymentState resolveNextHandler(TransactionState nextState) {
        return currentHandler;
    }
}
