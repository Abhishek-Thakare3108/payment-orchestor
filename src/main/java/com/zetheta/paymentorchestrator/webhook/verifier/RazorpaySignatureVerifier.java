package com.zetheta.paymentorchestrator.webhook.verifier;

import com.zetheta.paymentorchestrator.entity.GatewayName;
import com.zetheta.paymentorchestrator.webhook.WebhookSignatureVerifier;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

/**
 * Razorpay sends X-Razorpay-Signature: hmac_sha256(rawBody, webhookSecret).
 */
@Component
@Slf4j
public class RazorpaySignatureVerifier implements WebhookSignatureVerifier {

    @Override
    public GatewayName gateway() {
        return GatewayName.RAZORPAY;
    }

    @Override
    public boolean verify(byte[] rawBody, String signature, String secret) {
        try {
            if (signature == null || secret == null) return false;
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            String expected = HexFormat.of().formatHex(mac.doFinal(rawBody));
            return expected.equals(signature);
        } catch (Exception e) {
            log.warn("Razorpay signature verification failed: {}", e.getMessage());
            return false;
        }
    }
}
