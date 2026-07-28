package com.zetheta.paymentorchestrator.exception;

public class IdempotencyConflictException extends RuntimeException {

    public enum Reason { HASH_MISMATCH, REQUEST_IN_PROGRESS }

    private final Reason reason;

    public IdempotencyConflictException(String message, Reason reason) {
        super(message);
        this.reason = reason;
    }

    public Reason getReason() {
        return reason;
    }
}
