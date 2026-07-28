package com.zetheta.paymentorchestrator.routing;

import com.zetheta.paymentorchestrator.entity.GatewayName;
import com.zetheta.paymentorchestrator.exception.GatewayException;
import com.zetheta.paymentorchestrator.gateway.PaymentGateway;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@Slf4j
public class GatewayRouter {

    private final Map<GatewayName, PaymentGateway> gatewayMap;

    public GatewayRouter(List<PaymentGateway> gateways) {
        this.gatewayMap = gateways.stream()
                .collect(Collectors.toMap(PaymentGateway::getGatewayName, Function.identity()));
    }

    /**
     * Select the best healthy gateway for the given routing context.
     * Respects preferredGateway hint and excludedGateways for failover.
     */
    public PaymentGateway route(RoutingContext context) {
        // Honour preferred gateway if healthy and not excluded
        if (context.getPreferredGateway() != null
                && !context.getExcludedGateways().contains(context.getPreferredGateway())) {
            PaymentGateway preferred = gatewayMap.get(context.getPreferredGateway());
            if (preferred != null && preferred.isHealthy()
                    && preferred.supportedPaymentMethods().contains(context.getPaymentMethod())) {
                log.debug("Routing txn={} to preferred gateway={}", context.getTransactionId(), preferred.getGatewayName());
                return preferred;
            }
        }

        // Fall through: pick first healthy gateway that supports the payment method
        return gatewayMap.values().stream()
                .filter(g -> !context.getExcludedGateways().contains(g.getGatewayName()))
                .filter(PaymentGateway::isHealthy)
                .filter(g -> g.supportedPaymentMethods().contains(context.getPaymentMethod()))
                .findFirst()
                .orElseThrow(() -> new GatewayException(
                        "No healthy gateway available for paymentMethod=" + context.getPaymentMethod(), false));
    }

    public PaymentGateway getByName(GatewayName name) {
        PaymentGateway gateway = gatewayMap.get(name);
        if (gateway == null) {
            throw new GatewayException("Gateway not found: " + name, false);
        }
        return gateway;
    }
}
