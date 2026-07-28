package com.zetheta.paymentorchestrator.webhook.verifier;

import com.zetheta.paymentorchestrator.entity.GatewayName;
import com.zetheta.paymentorchestrator.webhook.WebhookSignatureVerifier;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.HexFormat;

/**
 * PhonePe/UPI sends X-VERIFY: sha256(base64(payload) + "/v1/webhooks/upi" + saltKey) + "###" + saltIndex
 * We verify the SHA-256 portion against the header value before "###".
 */
@Component
@Slf4j
public class UpiSignatureVerifier implements WebhookSignatureVerifier {

    private static final String ENDPOINT = "/api/v1/webhooks/upi";

    @Override
    public GatewayName gateway() {
        return GatewayName.PHONEPE;
    }

    @Override
    public boolean verify(byte[] rawBody, String signature, String secret) {
        try {
            if (signature == null || secret == null) return false;

            // signature format: <sha256hex>###<saltIndex>
            String hashPart = signature.contains("###")
                    ? signature.substring(0, signature.indexOf("###"))
                    : signature;

            String encoded  = Base64.getEncoder().encodeToString(rawBody);
            String toHash   = encoded + ENDPOINT + secret;
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            String expected = HexFormat.of().formatHex(
                    digest.digest(toHash.getBytes(StandardCharsets.UTF_8)));
            return expected.equalsIgnoreCase(hashPart);
        } catch (Exception e) {
            log.warn("UPI signature verification failed: {}", e.getMessage());
            return false;
        }
    }
}
