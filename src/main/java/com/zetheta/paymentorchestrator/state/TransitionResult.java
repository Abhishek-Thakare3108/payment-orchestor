package com.zetheta.paymentorchestrator.state;

import com.zetheta.paymentorchestrator.entity.PaymentStatus;
import com.zetheta.paymentorchestrator.entity.TransactionState;
import lombok.Builder;
import lombok.Getter;

import java.util.UUID;

/**
 * Immutable result of a state transition.
 * Carries the new internal state, the corresponding external PaymentStatus,
 * and an optional human-readable note for the audit log.
 */
@Getter
@Builder
public class TransitionResult {

    private final UUID transactionId;
    private final TransactionState previousState;
    private final TransactionState newState;
    private final TransitionEvent  event;
    private final PaymentStatus    newPaymentStatus;
    private final String           auditNote;
    private final boolean          terminal;

    public static TransitionResult of(UUID transactionId,
                                      TransactionState from,
                                      TransactionState to,
                                      TransitionEvent event,
                                      PaymentStatus paymentStatus,
                                      String auditNote) {
        return TransitionResult.builder()
                .transactionId(transactionId)
                .previousState(from)
                .newState(to)
                .event(event)
                .newPaymentStatus(paymentStatus)
                .auditNote(auditNote)
                .terminal(to.isTerminal())
                .build();
    }
}
