package com.zetheta.paymentorchestrator.controller;

import com.zetheta.paymentorchestrator.dto.ApiResponse;
import com.zetheta.paymentorchestrator.entity.GatewayName;
import com.zetheta.paymentorchestrator.webhook.WebhookService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Receives inbound webhook events from payment gateways.
 *
 * Each endpoint:
 *   - Reads the raw body as bytes (required for HMAC signature verification)
 *   - Extracts the gateway-specific signature header
 *   - Delegates all processing to WebhookService
 *
 * All endpoints return 200 immediately after persisting the event.
 * Gateways retry on non-2xx, so we must not return 4xx/5xx for business logic errors.
 * Signature failures are the only case where we return 401.
 */
@RestController
@RequestMapping("/api/v1/webhooks")
@Slf4j
public class WebhookController {

    private final WebhookService webhookService;

    public WebhookController(WebhookService webhookService) {
        this.webhookService = webhookService;
    }

    /**
     * POST /api/v1/webhooks/stripe
     * Header: Stripe-Signature: t=<ts>,v1=<hmac>
     * Header: Stripe-Event-Type: payment_intent.succeeded
     * Header: Stripe-Event-Id: evt_xxx  (used as deduplication key)
     */
    @PostMapping("/stripe")
    public ResponseEntity<ApiResponse<String>> stripe(
            @RequestBody byte[] rawBody,
            @RequestHeader(value = "Stripe-Signature",  required = false) String signature,
            @RequestHeader(value = "Stripe-Event-Type", required = false) String eventType,
            @RequestHeader(value = "Stripe-Event-Id",   required = false) String eventId) {

        String dedupKey = "stripe:" + (eventId != null ? eventId : UUID.randomUUID().toString());
        log.info("Stripe webhook received: eventType={} eventId={}", eventType, eventId);

        UUID id = webhookService.process(GatewayName.STRIPE, rawBody, signature,
                eventType != null ? eventType : "", dedupKey);
        return ResponseEntity.ok(ApiResponse.ok("Webhook accepted", id != null ? id.toString() : ""));
    }

    /**
     * POST /api/v1/webhooks/razorpay
     * Header: X-Razorpay-Signature: <hmac_sha256>
     * Header: X-Razorpay-Event-Id: <event_id>
     * Body JSON contains "event" field with the event type.
     */
    @PostMapping("/razorpay")
    public ResponseEntity<ApiResponse<String>> razorpay(
            @RequestBody byte[] rawBody,
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature,
            @RequestHeader(value = "X-Razorpay-Event-Id",  required = false) String eventId) {

        // Extract event type from JSON body
        String eventType = extractJsonField(rawBody, "event");
        String dedupKey  = "razorpay:" + (eventId != null ? eventId : UUID.randomUUID().toString());
        log.info("Razorpay webhook received: eventType={} eventId={}", eventType, eventId);

        UUID id = webhookService.process(GatewayName.RAZORPAY, rawBody, signature,
                eventType, dedupKey);
        return ResponseEntity.ok(ApiResponse.ok("Webhook accepted", id != null ? id.toString() : ""));
    }

    /**
     * POST /api/v1/webhooks/payu
     * PayU posts form-encoded or JSON. Signature is embedded in the payload as "hash".
     * Header: X-PayU-Signature is not standard — hash is inside the body.
     */
    @PostMapping("/payu")
    public ResponseEntity<ApiResponse<String>> payu(
            @RequestBody byte[] rawBody) {

        // PayU embeds the hash inside the payload; no separate header
        String txnId    = extractJsonField(rawBody, "txnid");
        String status   = extractJsonField(rawBody, "status");
        String dedupKey = "payu:" + txnId + ":" + status;
        log.info("PayU webhook received: txnId={} status={}", txnId, status);

        UUID id = webhookService.process(GatewayName.PAYU, rawBody, null, status, dedupKey);
        return ResponseEntity.ok(ApiResponse.ok("Webhook accepted", id != null ? id.toString() : ""));
    }

    /**
     * POST /api/v1/webhooks/upi
     * PhonePe/UPI sends X-VERIFY: <sha256>###<saltIndex>
     * Body is base64-encoded JSON wrapped in {"response": "<base64>"}.
     */
    @PostMapping("/upi")
    public ResponseEntity<ApiResponse<String>> upi(
            @RequestBody byte[] rawBody,
            @RequestHeader(value = "X-VERIFY", required = false) String signature) {

        String merchantTxnId = extractJsonField(rawBody, "merchantTransactionId");
        String eventCode     = extractJsonField(rawBody, "code");
        String dedupKey      = "upi:" + (merchantTxnId != null ? merchantTxnId : UUID.randomUUID().toString());
        log.info("UPI webhook received: merchantTxnId={} code={}", merchantTxnId, eventCode);

        UUID id = webhookService.process(GatewayName.PHONEPE, rawBody, signature,
                eventCode != null ? eventCode : "", dedupKey);
        return ResponseEntity.ok(ApiResponse.ok("Webhook accepted", id != null ? id.toString() : ""));
    }

    // ── Helper ────────────────────────────────────────────────────────────────

    /**
     * Extracts a top-level string field from a JSON byte array without a full parse.
     * Falls back to empty string on any error.
     */
    private String extractJsonField(byte[] body, String field) {
        try {
            String json = new String(body, java.nio.charset.StandardCharsets.UTF_8);
            // Simple regex-free extraction for top-level string fields
            String search = "\"" + field + "\"";
            int idx = json.indexOf(search);
            if (idx == -1) return "";
            int colon = json.indexOf(':', idx + search.length());
            if (colon == -1) return "";
            int start = json.indexOf('"', colon + 1);
            if (start == -1) return "";
            int end = json.indexOf('"', start + 1);
            if (end == -1) return "";
            return json.substring(start + 1, end);
        } catch (Exception e) {
            return "";
        }
    }
}
