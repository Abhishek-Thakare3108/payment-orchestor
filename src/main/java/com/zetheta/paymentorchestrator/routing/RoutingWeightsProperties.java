package com.zetheta.paymentorchestrator.routing;

import jakarta.annotation.PostConstruct;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Configurable weights for the five scoring dimensions.
 * All weights must be in [0.0, 1.0] and must sum to exactly 1.0.
 *
 * application.properties keys:
 *   routing.weights.success-rate
 *   routing.weights.latency
 *   routing.weights.cost
 *   routing.weights.health
 *   routing.weights.payment-method-fit
 */
@Component
@ConfigurationProperties(prefix = "routing.weights")
@Validated
@Getter
@Setter
public class RoutingWeightsProperties {

    @DecimalMin("0.0") @DecimalMax("1.0")
    private double successRate = 0.35;

    @DecimalMin("0.0") @DecimalMax("1.0")
    private double latency = 0.20;

    @DecimalMin("0.0") @DecimalMax("1.0")
    private double cost = 0.15;

    @DecimalMin("0.0") @DecimalMax("1.0")
    private double health = 0.20;

    @DecimalMin("0.0") @DecimalMax("1.0")
    private double paymentMethodFit = 0.10;

    @PostConstruct
    public void validate() {
        double sum = BigDecimal.valueOf(successRate)
                .add(BigDecimal.valueOf(latency))
                .add(BigDecimal.valueOf(cost))
                .add(BigDecimal.valueOf(health))
                .add(BigDecimal.valueOf(paymentMethodFit))
                .setScale(10, RoundingMode.HALF_UP)
                .doubleValue();

        if (Math.abs(sum - 1.0) > 0.0001) {
            throw new IllegalStateException(
                "routing.weights must sum to 1.0 — current sum: " + sum
            );
        }
    }
}
