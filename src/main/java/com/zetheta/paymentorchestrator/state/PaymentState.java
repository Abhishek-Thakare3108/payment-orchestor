package com.zetheta.paymentorchestrator.state;

import com.zetheta.paymentorchestrator.entity.Transaction;
import com.zetheta.paymentorchestrator.entity.TransactionState;

import java.util.Set;

/**
 * State Pattern contract.
 *
 * Each implementation represents one node in the FSM and owns:
 *   - which state it handles  (getState)
 *   - which events it accepts (supportedEvents)
 *   - the transition logic    (handle)
 *
 * Implementations are Spring @Component beans collected by the
 * PaymentStateMachine via constructor injection.
 */
public interface PaymentState {

    /** The FSM state this handler is responsible for. */
    TransactionState getState();

    /** Events this state can respond to. Used for fast pre-validation. */
    Set<TransitionEvent> supportedEvents();

    /**
     * Execute the transition triggered by {@code event} on {@code transaction}.
     *
     * @param transaction the current transaction (not yet mutated)
     * @param event       the business event driving the transition
     * @return a TransitionResult describing the new state and audit metadata
     * @throws com.zetheta.paymentorchestrator.exception.InvalidStateTransitionException
     *         if the event is not valid for this state
     */
    TransitionResult handle(Transaction transaction, TransitionEvent event);
}
