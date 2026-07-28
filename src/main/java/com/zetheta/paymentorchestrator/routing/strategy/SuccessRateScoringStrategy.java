package com.zetheta.paymentorchestrator.routing.strategy;

import com.zetheta.paymentorchestrator.entity.GatewayConfig;
import com.zetheta.paymentorchestrator.entity.GatewayMetrics;
import com.zetheta.paymentorchestrator.repository.GatewayMetricsRepository;
import com.zetheta.paymentorchestrator.routing.RoutingContext;
import com.zetheta.paymentorchestrator.routing.ScoringStrategy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Scores a gateway by its rolling success rate over the last hour.
 *
 * Score = successRate / 100.0  (successRate is stored as 0–100 in GatewayMetrics)
 *
 * Falls back to the gateway's configured successRateThreshold if no metrics exist,
 * so a brand-new gateway is not penalised to zero on first use.
 */
@Component
@RequiredArgsConstructor
public class SuccessRateScoringStrategy implements ScoringStrategy {

    private final GatewayMetricsRepository metricsRepository;

    @Override
    public String name() {
        return "SUCCESS_RATE";
    }

    @Override
    public double score(GatewayConfig config, RoutingContext context) {
        Instant windowStart = Instant.now().minus(1, ChronoUnit.HOURS);

        List<GatewayMetrics> windows = metricsRepository
                .findByGatewayConfigIdAndWindowStartGreaterThanEqualOrderByWindowStartAsc(
                        config.getId(), windowStart);

        if (windows.isEmpty()) {
            // No recent data — use configured threshold as a conservative estimate
            return config.getSuccessRateThreshold()
                    .doubleValue() / 100.0;
        }

        // Weighted average across windows — more recent windows count more
        double weightedSum = 0.0;
        double totalWeight = 0.0;
        int size = windows.size();

        for (int i = 0; i < size; i++) {
            double weight = (double) (i + 1) / size; // older = lower weight
            weightedSum += windows.get(i).getSuccessRate().doubleValue() * weight;
            totalWeight += weight;
        }

        double rate = totalWeight > 0 ? weightedSum / totalWeight : 0.0;
        return clamp(rate / 100.0);
    }

    private double clamp(double v) {
        return Math.max(0.0, Math.min(1.0, v));
    }
}
