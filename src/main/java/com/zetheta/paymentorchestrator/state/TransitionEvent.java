package com.zetheta.paymentorchestrator.state;

/**
 * Every business event that can trigger a state transition.
 * The state machine receives an event and delegates to the current state handler
 * to decide whether the transition is valid and what the next state is.
 */
public enum TransitionEvent {

    // ── Routing ───────────────────────────────────────────────────────────────

    /** Routing engine has selected a gateway for the transaction. */
    GATEWAY_ROUTE_SELECTED,

    /** Routing engine selected a failover gateway after a primary failure. */
    FAILOVER_ROUTE_SELECTED,

    // ── Authorisation ─────────────────────────────────────────────────────────

    /** Auth request dispatched to the gateway. */
    AUTH_REQUESTED,

    /** Gateway confirmed the authorisation succeeded. */
    AUTH_SUCCESS,

    /** Gateway returned a hard decline or auth error. */
    AUTH_FAILURE,

    /** Auth request timed out with no response from the gateway. */
    AUTH_TIMED_OUT,

    // ── Capture ───────────────────────────────────────────────────────────────

    /** Capture request dispatched to the gateway. */
    CAPTURE_REQUESTED,

    /** Gateway confirmed the full amount was captured. */
    CAPTURE_SUCCESS,

    /** Gateway confirmed only a partial amount was captured. */
    PARTIAL_CAPTURE_SUCCESS,

    /** Capture request failed at the gateway. */
    CAPTURE_FAILURE,

    // ── Refund ────────────────────────────────────────────────────────────────

    /** Refund request dispatched to the gateway. */
    REFUND_REQUESTED,

    /** Gateway confirmed the refund succeeded. */
    REFUND_SUCCESS,

    /** Refund request failed at the gateway. */
    REFUND_FAILURE,

    // ── Settlement ────────────────────────────────────────────────────────────

    /** Funds confirmed settled into the merchant's account. */
    SETTLEMENT_CONFIRMED,

    // ── Failure / retry ───────────────────────────────────────────────────────

    /** All retries and failovers exhausted; terminal failure. */
    RETRIES_EXHAUSTED,

    /** External system or operator triggered a retry. */
    RETRY_REQUESTED
}
