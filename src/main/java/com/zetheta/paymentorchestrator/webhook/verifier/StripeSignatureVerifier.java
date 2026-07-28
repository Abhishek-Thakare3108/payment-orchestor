package com.zetheta.paymentorchestrator.webhook.verifier;

import com.zetheta.paymentorchestrator.entity.GatewayName;
import com.zetheta.paymentorchestrator.webhook.WebhookSignatureVerifier;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HexFormat;

/**
 * Stripe-Signature: t=<timestamp>,v1=<hmac_sha256(timestamp + "." + payload, secret)>
 * Rejects events older than 5 minutes to prevent replay attacks.
 */
@Component
@Slf4j
public class StripeSignatureVerifier implements WebhookSignatureVerifier {

    private static final long TOLERANCE_SECONDS = 300;

    @Override
    public GatewayName gateway() {
        return GatewayName.STRIPE;
    }

    @Override
    public boolean verify(byte[] rawBody, String signature, String secret) {
        try {
            if (signature == null || secret == null) return false;

            String timestamp = null;
            String v1 = null;
            for (String part : signature.split(",")) {
                if (part.startsWith("t="))  timestamp = part.substring(2);
                if (part.startsWith("v1=")) v1        = part.substring(3);
            }
            if (timestamp == null || v1 == null) return false;

            long ts = Long.parseLong(timestamp);
            if (Math.abs(Instant.now().getEpochSecond() - ts) > TOLERANCE_SECONDS) {
                log.warn("Stripe webhook timestamp too old: {}", ts);
                return false;
            }

            String signed   = timestamp + "." + new String(rawBody, StandardCharsets.UTF_8);
            String expected = hmacSha256Hex(signed, secret);
            return expected.equals(v1);
        } catch (Exception e) {
            log.warn("Stripe signature verification failed: {}", e.getMessage());
            return false;
        }
    }

    private String hmacSha256Hex(String data, String secret) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
    }
}
