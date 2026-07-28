package com.zetheta.paymentorchestrator.routing;

import com.zetheta.paymentorchestrator.entity.GatewayConfig;

/**
 * Strategy Pattern interface for a single scoring dimension.
 *
 * Each implementation scores one gateway candidate against one dimension
 * and returns a normalised value in [0.0, 1.0] where 1.0 is best.
 *
 * Implementations are Spring @Component beans collected by GatewayRoutingEngine.
 */
public interface ScoringStrategy {

    /**
     * Score a single gateway candidate for the given routing context.
     *
     * @param config  the gateway's configuration and health (pre-fetched, no DB call needed)
     * @param context the routing decision context
     * @return normalised score in [0.0, 1.0]
     */
    double score(GatewayConfig config, RoutingContext context);

    /** Human-readable name used in logs and debug output. */
    String name();
}
