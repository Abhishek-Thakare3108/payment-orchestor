package com.zetheta.paymentorchestrator.webhook.verifier;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zetheta.paymentorchestrator.entity.GatewayName;
import com.zetheta.paymentorchestrator.webhook.WebhookSignatureVerifier;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

/**
 * PayU computes: sha512(key|txnid|amount|productinfo|firstname|email|||||||||||salt)
 * The hash is sent in the payload field "hash".
 * We recompute it from the parsed payload and compare.
 */
@Component
@Slf4j
public class PayUSignatureVerifier implements WebhookSignatureVerifier {

    private final ObjectMapper objectMapper;

    public PayUSignatureVerifier(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public GatewayName gateway() {
        return GatewayName.PAYU;
    }

    @Override
    public boolean verify(byte[] rawBody, String signature, String secret) {
        try {
            JsonNode node = objectMapper.readTree(rawBody);
            String key         = text(node, "key");
            String txnid       = text(node, "txnid");
            String amount      = text(node, "amount");
            String productinfo = text(node, "productinfo");
            String firstname   = text(node, "firstname");
            String email       = text(node, "email");
            String status      = text(node, "status");
            String receivedHash = text(node, "hash");

            if (receivedHash == null) return false;

            // Reverse hash for response verification: salt|status||||||||||email|firstname|productinfo|amount|txnid|key
            String toHash = secret + "|" + status + "|||||||||||" +
                            email + "|" + firstname + "|" + productinfo + "|" + amount + "|" + txnid + "|" + key;

            MessageDigest digest = MessageDigest.getInstance("SHA-512");
            String expected = HexFormat.of().formatHex(
                    digest.digest(toHash.getBytes(StandardCharsets.UTF_8)));
            return expected.equalsIgnoreCase(receivedHash);
        } catch (Exception e) {
            log.warn("PayU signature verification failed: {}", e.getMessage());
            return false;
        }
    }

    private String text(JsonNode node, String field) {
        JsonNode n = node.get(field);
        return n != null ? n.asText("") : "";
    }
}
