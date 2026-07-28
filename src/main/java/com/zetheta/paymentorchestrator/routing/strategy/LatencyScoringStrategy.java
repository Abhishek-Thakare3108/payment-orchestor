package com.zetheta.paymentorchestrator.routing.strategy;

import com.zetheta.paymentorchestrator.entity.GatewayConfig;
import com.zetheta.paymentorchestrator.entity.GatewayHealth;
import com.zetheta.paymentorchestrator.routing.RoutingContext;
import com.zetheta.paymentorchestrator.routing.ScoringStrategy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Scores a gateway inversely proportional to its average response latency.
 *
 * Score = 1.0 - clamp(avgLatencyMs / maxAcceptableMs, 0, 1)
 *
 * A gateway with 0 ms latency scores 1.0.
 * A gateway at or above maxAcceptableMs scores 0.0.
 * A gateway with no latency data scores 0.5 (neutral).
 */
@Component
public class LatencyScoringStrategy implements ScoringStrategy {

    private final long maxAcceptableMs;

    public LatencyScoringStrategy(
            @Value("${routing.latency.max-acceptable-ms:3000}") long maxAcceptableMs) {
        this.maxAcceptableMs = maxAcceptableMs;
    }

    @Override
    public String name() {
        return "LATENCY";
    }

    @Override
    public double score(GatewayConfig config, RoutingContext context) {
        GatewayHealth health = config.getHealth();

        if (health == null || health.getAvgLatencyMs() == null) {
            return 0.5; // no data — neutral score
        }

        long latency = health.getAvgLatencyMs();
        double ratio = (double) latency / maxAcceptableMs;
        return clamp(1.0 - ratio);
    }

    private double clamp(double v) {
        return Math.max(0.0, Math.min(1.0, v));
    }
}
