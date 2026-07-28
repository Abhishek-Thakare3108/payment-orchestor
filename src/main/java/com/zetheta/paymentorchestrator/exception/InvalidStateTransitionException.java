package com.zetheta.paymentorchestrator.exception;

import com.zetheta.paymentorchestrator.entity.TransactionState;
import com.zetheta.paymentorchestrator.state.TransitionEvent;

import java.util.UUID;

public class InvalidStateTransitionException extends RuntimeException {

    private final TransactionState from;
    private final TransactionState to;
    private final TransitionEvent event;
    private final UUID transactionId;

    public InvalidStateTransitionException(TransactionState from, TransactionState to,
                                           TransitionEvent event, UUID transactionId) {
        super(String.format(
            "Invalid transition [%s] → [%s] via event [%s] for transaction [%s]",
            from, to, event, transactionId
        ));
        this.from = from;
        this.to = to;
        this.event = event;
        this.transactionId = transactionId;
    }

    public InvalidStateTransitionException(TransactionState from, TransactionState to) {
        this(from, to, null, null);
    }

    public TransactionState getFrom()          { return from; }
    public TransactionState getTo()            { return to; }
    public TransitionEvent  getEvent()         { return event; }
    public UUID             getTransactionId() { return transactionId; }
}
