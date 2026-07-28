package com.zetheta.paymentorchestrator.routing;

import com.zetheta.paymentorchestrator.entity.GatewayName;
import com.zetheta.paymentorchestrator.entity.PaymentMethod;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

/**
 * Immutable input to the routing engine for a single routing decision.
 * Built by the service layer and passed to GatewayRoutingEngine.route().
 */
@Getter
@Builder
public class RoutingContext {

    /** Transaction being routed — used for logging and audit. */
    private final UUID transactionId;

    private final BigDecimal amount;

    private final String currency;

    private final PaymentMethod paymentMethod;

    /**
     * Optional caller hint — the engine will boost this gateway's score
     * but will still route elsewhere if it is unhealthy or scores too low.
     */
    private final GatewayName preferredGateway;

    /**
     * Gateways to exclude from this routing decision.
     * Populated during failover to prevent re-selecting a gateway that just failed.
     */
    @Builder.Default
    private final Set<GatewayName> excludedGateways = Set.of();

    /** True when this is a failover attempt — affects logging and metrics. */
    @Builder.Default
    private final boolean failover = false;
}
