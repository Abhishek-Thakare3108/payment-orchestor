package com.zetheta.paymentorchestrator.routing;

import com.zetheta.paymentorchestrator.entity.GatewayName;
import lombok.Builder;
import lombok.Getter;

/**
 * Per-gateway scoring result produced by the routing engine.
 * Each dimension score is in [0.0, 1.0].
 * totalScore is the weighted sum of all dimensions.
 */
@Getter
@Builder
public class GatewayScore {

    private final GatewayName gateway;

    private final double successRateScore;
    private final double latencyScore;
    private final double costScore;
    private final double healthScore;
    private final double paymentMethodFitScore;

    /** Weighted sum — the value used for final ranking. */
    private final double totalScore;

    @Override
    public String toString() {
        return String.format(
            "GatewayScore{gateway=%s, total=%.4f [sr=%.2f, lat=%.2f, cost=%.2f, health=%.2f, fit=%.2f]}",
            gateway, totalScore,
            successRateScore, latencyScore, costScore, healthScore, paymentMethodFitScore
        );
    }
}
