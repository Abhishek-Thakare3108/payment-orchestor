package com.zetheta.paymentorchestrator.entity;

/**
 * Operational health state of a payment gateway as tracked by the circuit breaker.
 * The router uses isRoutable() to decide whether to send traffic to a gateway.
 *
 * Circuit breaker state machine:
 *   HEALTHY ──(failures exceed threshold)──► DEGRADED
 *   DEGRADED ──(consecutive failures)──────► CIRCUIT_OPEN
 *   CIRCUIT_OPEN ──(reset timer elapsed)──► HALF_OPEN
 *   HALF_OPEN ──(probe succeeds)───────────► HEALTHY
 *   HALF_OPEN ──(probe fails)──────────────► CIRCUIT_OPEN
 *   Any ──(operator action)────────────────► MAINTENANCE | DISABLED
 */
public enum GatewayHealthStatus {

    /** Gateway is responding normally; all traffic routed here. */
    HEALTHY("Healthy", true),

    /**
     * Success rate is below threshold but gateway is still accepting traffic.
     * Router may deprioritise this gateway.
     */
    DEGRADED("Degraded", true),

    /**
     * Circuit breaker is open — gateway is not receiving traffic.
     * Waiting for reset timer before probing.
     */
    CIRCUIT_OPEN("Circuit Open", false),

    /**
     * Circuit breaker is half-open — a single probe request is allowed
     * to test if the gateway has recovered.
     */
    HALF_OPEN("Half Open", true),

    /**
     * Gateway is under planned maintenance.
     * No traffic routed; alerts suppressed.
     */
    MAINTENANCE("Maintenance", false),

    /**
     * Gateway has been administratively disabled.
     * No traffic routed until explicitly re-enabled.
     */
    DISABLED("Disabled", false),

    /** Gateway is reachable but returning unexpected responses. */
    UNKNOWN("Unknown", false);

    // ─────────────────────────────────────────────────────────────────────────

    private final String displayName;
    private final boolean routable;

    GatewayHealthStatus(String displayName, boolean routable) {
        this.displayName = displayName;
        this.routable = routable;
    }

    public String getDisplayName() {
        return displayName;
    }

    /** Returns true if the router should consider sending traffic to this gateway. */
    public boolean isRoutable() {
        return routable;
    }

    public boolean isCircuitOpen() {
        return this == CIRCUIT_OPEN;
    }

    public boolean requiresProbe() {
        return this == HALF_OPEN;
    }
}
