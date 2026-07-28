package com.zetheta.paymentorchestrator.webhook;

import com.zetheta.paymentorchestrator.entity.GatewayName;

/**
 * Contract for gateway-specific HMAC signature verification.
 * Each implementation handles one gateway's signing scheme.
 * Implementations must never throw — return false on any verification failure.
 */
public interface WebhookSignatureVerifier {

    GatewayName gateway();

    /**
     * @param rawBody   raw request body bytes exactly as received (before any parsing)
     * @param signature value of the gateway's signature header
     * @param secret    webhook secret from GatewayProperties
     * @return true if the signature is valid
     */
    boolean verify(byte[] rawBody, String signature, String secret);
}
