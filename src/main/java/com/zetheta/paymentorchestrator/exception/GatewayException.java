package com.zetheta.paymentorchestrator.exception;

public class GatewayException extends RuntimeException {

    private final boolean retryable;

    public GatewayException(String message, boolean retryable) {
        super(message);
        this.retryable = retryable;
    }

    public boolean isRetryable() {
        return retryable;
    }
}
