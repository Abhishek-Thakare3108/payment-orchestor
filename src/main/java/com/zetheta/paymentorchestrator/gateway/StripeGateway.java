package com.zetheta.paymentorchestrator.gateway;

import com.zetheta.paymentorchestrator.config.GatewayProperties;
import com.zetheta.paymentorchestrator.dto.GatewayResponseDTO;
import com.zetheta.paymentorchestrator.entity.AttemptStatus;
import com.zetheta.paymentorchestrator.entity.GatewayName;
import com.zetheta.paymentorchestrator.entity.PaymentMethod;
import com.zetheta.paymentorchestrator.entity.PaymentStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Set;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class StripeGateway implements PaymentGateway {

    private final GatewayProperties properties;

    private static final Set<PaymentMethod> SUPPORTED = Set.of(
        PaymentMethod.CREDIT_CARD,
        PaymentMethod.DEBIT_CARD,
        PaymentMethod.PREPAID_CARD,
        PaymentMethod.BANK_TRANSFER,
        PaymentMethod.WALLET,
        PaymentMethod.BNPL
    );

    @Override
    public GatewayName getGatewayName() {
        return GatewayName.STRIPE;
    }

    @Override
    public Set<PaymentMethod> supportedPaymentMethods() {
        return SUPPORTED;
    }

    @Override
    public GatewayResponseDTO authorize(GatewayRequest request) {
        log.info("[Stripe] authorize | orderId={} method={} amount={} {}",
                request.getOrderId(), request.getPaymentMethod(),
                request.getAmount(), request.getCurrency());

        long sentAt = System.currentTimeMillis();

        // Simulate 3DS required for card payments above threshold
        boolean requires3ds = request.getPaymentMethod().isCard()
                && request.getAmount().doubleValue() > 5000;

        if (requires3ds) {
            return GatewayResponseDTO.builder()
                    .gatewayName(GatewayName.STRIPE)
                    .success(true)
                    .paymentStatus(PaymentStatus.REQUIRES_ACTION)
                    .attemptStatus(AttemptStatus.SENT)
                    .gatewayTransactionId("pi_" + UUID.randomUUID().toString().replace("-", "").substring(0, 24))
                    .rawResponse(mockPaymentIntentRequiresActionResponse(request))
                    .nextAction(GatewayResponseDTO.NextActionDTO.builder()
                            .type("redirect_to_url")
                            .redirectUrl("https://hooks.stripe.com/3d_secure_2/mock_redirect")
                            .expiresAt(Instant.now().plus(15, ChronoUnit.MINUTES))
                            .build())
                    .respondedAt(Instant.now())
                    .latencyMs(System.currentTimeMillis() - sentAt)
                    .build();
        }

        return GatewayResponseDTO.builder()
                .gatewayName(GatewayName.STRIPE)
                .success(true)
                .paymentStatus(PaymentStatus.AUTHORIZED)
                .attemptStatus(AttemptStatus.SUCCESS)
                .gatewayTransactionId("pi_" + UUID.randomUUID().toString().replace("-", "").substring(0, 24))
                .gatewayReferenceId("ch_" + UUID.randomUUID().toString().replace("-", "").substring(0, 24))
                .rawResponse(mockPaymentIntentAuthorizedResponse(request))
                .respondedAt(Instant.now())
                .latencyMs(System.currentTimeMillis() - sentAt)
                .build();
    }

    @Override
    public GatewayResponseDTO capture(GatewayRequest request) {
        log.info("[Stripe] capture | paymentIntentId={} amount={} {}",
                request.getGatewayTransactionId(), request.getOperationAmount(), request.getCurrency());

        long sentAt = System.currentTimeMillis();

        return GatewayResponseDTO.builder()
                .gatewayName(GatewayName.STRIPE)
                .success(true)
                .paymentStatus(PaymentStatus.CAPTURED)
                .attemptStatus(AttemptStatus.SUCCESS)
                .gatewayTransactionId(request.getGatewayTransactionId())
                .gatewayReferenceId(request.getGatewayReferenceId())
                .rawResponse(mockCaptureResponse(request))
                .respondedAt(Instant.now())
                .latencyMs(System.currentTimeMillis() - sentAt)
                .build();
    }

    @Override
    public GatewayResponseDTO refund(GatewayRequest request) {
        log.info("[Stripe] refund | chargeId={} amount={} reason={}",
                request.getGatewayTransactionId(), request.getOperationAmount(), request.getRefundReason());

        long sentAt = System.currentTimeMillis();

        return GatewayResponseDTO.builder()
                .gatewayName(GatewayName.STRIPE)
                .success(true)
                .paymentStatus(PaymentStatus.REFUNDED)
                .attemptStatus(AttemptStatus.SUCCESS)
                .gatewayTransactionId("re_" + UUID.randomUUID().toString().replace("-", "").substring(0, 24))
                .gatewayReferenceId(request.getGatewayTransactionId())
                .rawResponse(mockRefundResponse(request))
                .respondedAt(Instant.now())
                .latencyMs(System.currentTimeMillis() - sentAt)
                .build();
    }

    @Override
    public GatewayResponseDTO fetchStatus(GatewayRequest request) {
        log.info("[Stripe] fetchStatus | paymentIntentId={}", request.getGatewayTransactionId());

        long sentAt = System.currentTimeMillis();

        return GatewayResponseDTO.builder()
                .gatewayName(GatewayName.STRIPE)
                .success(true)
                .paymentStatus(PaymentStatus.CAPTURED)
                .attemptStatus(AttemptStatus.SUCCESS)
                .gatewayTransactionId(request.getGatewayTransactionId())
                .rawResponse("{\"id\":\"" + request.getGatewayTransactionId() + "\",\"object\":\"payment_intent\",\"status\":\"succeeded\"}")
                .respondedAt(Instant.now())
                .latencyMs(System.currentTimeMillis() - sentAt)
                .build();
    }

    @Override
    public boolean isHealthy() {
        return true;
    }

    // ── Mock response builders ────────────────────────────────────────────────

    private String mockPaymentIntentAuthorizedResponse(GatewayRequest r) {
        return "{\"id\":\"pi_mock\",\"object\":\"payment_intent\","
                + "\"amount\":" + r.getAmount().movePointRight(2).intValue()
                + ",\"currency\":\"" + r.getCurrency().toLowerCase() + "\""
                + ",\"status\":\"requires_capture\""
                + ",\"metadata\":{\"order_id\":\"" + r.getOrderId() + "\"}}";
    }

    private String mockPaymentIntentRequiresActionResponse(GatewayRequest r) {
        return "{\"id\":\"pi_mock\",\"object\":\"payment_intent\","
                + "\"amount\":" + r.getAmount().movePointRight(2).intValue()
                + ",\"currency\":\"" + r.getCurrency().toLowerCase() + "\""
                + ",\"status\":\"requires_action\""
                + ",\"next_action\":{\"type\":\"redirect_to_url\"}}";
    }

    private String mockCaptureResponse(GatewayRequest r) {
        return "{\"id\":\"" + r.getGatewayTransactionId() + "\",\"object\":\"payment_intent\""
                + ",\"status\":\"succeeded\""
                + ",\"amount_received\":" + (r.getOperationAmount() != null
                        ? r.getOperationAmount().movePointRight(2).intValue() : 0) + "}";
    }

    private String mockRefundResponse(GatewayRequest r) {
        return "{\"id\":\"re_mock\",\"object\":\"refund\""
                + ",\"amount\":" + (r.getOperationAmount() != null
                        ? r.getOperationAmount().movePointRight(2).intValue() : 0)
                + ",\"charge\":\"" + r.getGatewayTransactionId() + "\""
                + ",\"status\":\"succeeded\"}";
    }
}
