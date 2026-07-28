package com.zetheta.paymentorchestrator.webhook;

import com.zetheta.paymentorchestrator.entity.GatewayName;
import com.zetheta.paymentorchestrator.entity.WebhookEventType;
import com.zetheta.paymentorchestrator.state.TransitionEvent;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;

/**
 * Maps raw gateway event type strings to canonical WebhookEventType and
 * the TransitionEvent that should be fired on the state machine.
 *
 * TransitionEvent is Optional — some webhook events (e.g. DISPUTE_CREATED)
 * are recorded for audit but do not drive a state transition.
 */
@Component
public class WebhookEventMapper {

    // ── Stripe ────────────────────────────────────────────────────────────────

    private static final Map<String, WebhookEventType> STRIPE_TYPES = Map.of(
            "payment_intent.succeeded",          WebhookEventType.PAYMENT_SUCCEEDED,
            "payment_intent.payment_failed",     WebhookEventType.PAYMENT_FAILED,
            "payment_intent.canceled",           WebhookEventType.PAYMENT_CANCELLED,
            "payment_intent.requires_action",    WebhookEventType.PAYMENT_ACTION_REQUIRED,
            "charge.captured",                   WebhookEventType.AUTHORIZATION_CAPTURED,
            "charge.refunded",                   WebhookEventType.REFUND_SUCCEEDED,
            "charge.dispute.created",            WebhookEventType.DISPUTE_CREATED,
            "charge.dispute.closed",             WebhookEventType.DISPUTE_CLOSED
    );

    private static final Map<WebhookEventType, TransitionEvent> STRIPE_TRANSITIONS = Map.of(
            WebhookEventType.PAYMENT_SUCCEEDED,       TransitionEvent.CAPTURE_SUCCESS,
            WebhookEventType.PAYMENT_FAILED,          TransitionEvent.AUTH_FAILURE,
            WebhookEventType.AUTHORIZATION_CAPTURED,  TransitionEvent.CAPTURE_SUCCESS,
            WebhookEventType.REFUND_SUCCEEDED,        TransitionEvent.REFUND_SUCCESS
    );

    // ── Razorpay ──────────────────────────────────────────────────────────────

    private static final Map<String, WebhookEventType> RAZORPAY_TYPES = Map.of(
            "payment.captured",    WebhookEventType.AUTHORIZATION_CAPTURED,
            "payment.failed",      WebhookEventType.PAYMENT_FAILED,
            "payment.authorized",  WebhookEventType.AUTHORIZATION_CREATED,
            "refund.created",      WebhookEventType.REFUND_CREATED,
            "refund.processed",    WebhookEventType.REFUND_SUCCEEDED,
            "refund.failed",       WebhookEventType.REFUND_FAILED,
            "dispute.created",     WebhookEventType.DISPUTE_CREATED,
            "dispute.won",         WebhookEventType.DISPUTE_RESOLVED
    );

    private static final Map<WebhookEventType, TransitionEvent> RAZORPAY_TRANSITIONS = Map.of(
            WebhookEventType.AUTHORIZATION_CAPTURED, TransitionEvent.CAPTURE_SUCCESS,
            WebhookEventType.AUTHORIZATION_CREATED,  TransitionEvent.AUTH_SUCCESS,
            WebhookEventType.PAYMENT_FAILED,         TransitionEvent.AUTH_FAILURE,
            WebhookEventType.REFUND_SUCCEEDED,       TransitionEvent.REFUND_SUCCESS,
            WebhookEventType.REFUND_FAILED,          TransitionEvent.REFUND_FAILURE
    );

    // ── PayU ──────────────────────────────────────────────────────────────────

    private static final Map<String, WebhookEventType> PAYU_TYPES = Map.of(
            "success",         WebhookEventType.PAYMENT_SUCCEEDED,
            "failure",         WebhookEventType.PAYMENT_FAILED,
            "pending",         WebhookEventType.PAYMENT_PENDING,
            "refund_success",  WebhookEventType.REFUND_SUCCEEDED,
            "refund_failed",   WebhookEventType.REFUND_FAILED
    );

    private static final Map<WebhookEventType, TransitionEvent> PAYU_TRANSITIONS = Map.of(
            WebhookEventType.PAYMENT_SUCCEEDED, TransitionEvent.CAPTURE_SUCCESS,
            WebhookEventType.PAYMENT_FAILED,    TransitionEvent.AUTH_FAILURE,
            WebhookEventType.REFUND_SUCCEEDED,  TransitionEvent.REFUND_SUCCESS,
            WebhookEventType.REFUND_FAILED,     TransitionEvent.REFUND_FAILURE
    );

    // ── UPI / PhonePe ─────────────────────────────────────────────────────────

    private static final Map<String, WebhookEventType> UPI_TYPES = Map.of(
            "PAYMENT_SUCCESS",  WebhookEventType.PAYMENT_SUCCEEDED,
            "PAYMENT_ERROR",    WebhookEventType.PAYMENT_FAILED,
            "PAYMENT_PENDING",  WebhookEventType.PAYMENT_PENDING,
            "REFUND_SUCCESS",   WebhookEventType.REFUND_SUCCEEDED,
            "REFUND_FAILED",    WebhookEventType.REFUND_FAILED
    );

    private static final Map<WebhookEventType, TransitionEvent> UPI_TRANSITIONS = Map.of(
            WebhookEventType.PAYMENT_SUCCEEDED, TransitionEvent.CAPTURE_SUCCESS,
            WebhookEventType.PAYMENT_FAILED,    TransitionEvent.AUTH_FAILURE,
            WebhookEventType.REFUND_SUCCEEDED,  TransitionEvent.REFUND_SUCCESS,
            WebhookEventType.REFUND_FAILED,     TransitionEvent.REFUND_FAILURE
    );

    // ── Public API ────────────────────────────────────────────────────────────

    public WebhookEventType mapEventType(GatewayName gateway, String rawEventType) {
        Map<String, WebhookEventType> map = switch (gateway) {
            case STRIPE   -> STRIPE_TYPES;
            case RAZORPAY -> RAZORPAY_TYPES;
            case PAYU     -> PAYU_TYPES;
            case PHONEPE  -> UPI_TYPES;
            default       -> Map.of();
        };
        return map.getOrDefault(rawEventType, WebhookEventType.UNKNOWN);
    }

    public Optional<TransitionEvent> mapTransitionEvent(GatewayName gateway, WebhookEventType eventType) {
        Map<WebhookEventType, TransitionEvent> map = switch (gateway) {
            case STRIPE   -> STRIPE_TRANSITIONS;
            case RAZORPAY -> RAZORPAY_TRANSITIONS;
            case PAYU     -> PAYU_TRANSITIONS;
            case PHONEPE  -> UPI_TRANSITIONS;
            default       -> Map.of();
        };
        return Optional.ofNullable(map.get(eventType));
    }
}
