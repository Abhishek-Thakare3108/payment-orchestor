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
public class PayUGateway implements PaymentGateway {

    private final GatewayProperties properties;

    private static final Set<PaymentMethod> SUPPORTED = Set.of(
        PaymentMethod.CREDIT_CARD,
        PaymentMethod.DEBIT_CARD,
        PaymentMethod.NET_BANKING,
        PaymentMethod.UPI_COLLECT,
        PaymentMethod.UPI_INTENT,
        PaymentMethod.WALLET,
        PaymentMethod.EMI,
        PaymentMethod.BNPL
    );

    @Override
    public GatewayName getGatewayName() {
        return GatewayName.PAYU;
    }

    @Override
    public Set<PaymentMethod> supportedPaymentMethods() {
        return SUPPORTED;
    }

    @Override
    public GatewayResponseDTO authorize(GatewayRequest request) {
        log.info("[PayU] authorize | orderId={} method={} amount={} {}",
                request.getOrderId(), request.getPaymentMethod(),
                request.getAmount(), request.getCurrency());

        long sentAt = System.currentTimeMillis();

        // Net-banking always requires a redirect to the bank page
        boolean requiresRedirect = request.getPaymentMethod() == PaymentMethod.NET_BANKING
                || request.getPaymentMethod().isUpi();

        if (requiresRedirect) {
            String txnId = "payu_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
            return GatewayResponseDTO.builder()
                    .gatewayName(GatewayName.PAYU)
                    .success(true)
                    .paymentStatus(PaymentStatus.REDIRECTED)
                    .attemptStatus(AttemptStatus.SENT)
                    .gatewayTransactionId(txnId)
                    .gatewayReferenceId(request.getOrderId())
                    .rawResponse(mockRedirectResponse(request, txnId))
                    .nextAction(GatewayResponseDTO.NextActionDTO.builder()
                            .type("redirect_to_url")
                            .redirectUrl(properties.getPayu().getBaseUrl()
                                    + "/_payment?txnid=" + txnId
                                    + "&amount=" + request.getAmount()
                                    + "&productinfo=" + request.getOrderId())
                            .expiresAt(Instant.now().plus(15, ChronoUnit.MINUTES))
                            .build())
                    .respondedAt(Instant.now())
                    .latencyMs(System.currentTimeMillis() - sentAt)
                    .build();
        }

        // Card / wallet — direct authorisation
        String txnId = "payu_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        return GatewayResponseDTO.builder()
                .gatewayName(GatewayName.PAYU)
                .success(true)
                .paymentStatus(PaymentStatus.AUTHORIZED)
                .attemptStatus(AttemptStatus.SUCCESS)
                .gatewayTransactionId(txnId)
                .gatewayReferenceId(request.getOrderId())
                .rawResponse(mockAuthorizeResponse(request, txnId))
                .respondedAt(Instant.now())
                .latencyMs(System.currentTimeMillis() - sentAt)
                .build();
    }

    @Override
    public GatewayResponseDTO capture(GatewayRequest request) {
        log.info("[PayU] capture | txnId={} amount={} {}",
                request.getGatewayTransactionId(), request.getOperationAmount(), request.getCurrency());

        long sentAt = System.currentTimeMillis();

        return GatewayResponseDTO.builder()
                .gatewayName(GatewayName.PAYU)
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
        log.info("[PayU] refund | txnId={} amount={} reason={}",
                request.getGatewayTransactionId(), request.getOperationAmount(), request.getRefundReason());

        long sentAt = System.currentTimeMillis();

        return GatewayResponseDTO.builder()
                .gatewayName(GatewayName.PAYU)
                .success(true)
                .paymentStatus(PaymentStatus.REFUNDED)
                .attemptStatus(AttemptStatus.SUCCESS)
                .gatewayTransactionId("payu_rfnd_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12))
                .gatewayReferenceId(request.getGatewayTransactionId())
                .rawResponse(mockRefundResponse(request))
                .respondedAt(Instant.now())
                .latencyMs(System.currentTimeMillis() - sentAt)
                .build();
    }

    @Override
    public GatewayResponseDTO fetchStatus(GatewayRequest request) {
        log.info("[PayU] fetchStatus | txnId={}", request.getGatewayTransactionId());

        long sentAt = System.currentTimeMillis();

        return GatewayResponseDTO.builder()
                .gatewayName(GatewayName.PAYU)
                .success(true)
                .paymentStatus(PaymentStatus.CAPTURED)
                .attemptStatus(AttemptStatus.SUCCESS)
                .gatewayTransactionId(request.getGatewayTransactionId())
                .rawResponse("{\"txnid\":\"" + request.getGatewayTransactionId()
                        + "\",\"status\":\"success\",\"mihpayid\":\"mock_mihpayid\"}")
                .respondedAt(Instant.now())
                .latencyMs(System.currentTimeMillis() - sentAt)
                .build();
    }

    @Override
    public boolean isHealthy() {
        return true;
    }

    // ── Mock response builders ────────────────────────────────────────────────

    private String mockAuthorizeResponse(GatewayRequest r, String txnId) {
        return "{\"txnid\":\"" + txnId + "\",\"amount\":\"" + r.getAmount()
                + "\",\"productinfo\":\"" + r.getOrderId()
                + "\",\"status\":\"authorized\",\"mode\":\"" + r.getPaymentMethod().name().toLowerCase() + "\"}";
    }

    private String mockRedirectResponse(GatewayRequest r, String txnId) {
        return "{\"txnid\":\"" + txnId + "\",\"amount\":\"" + r.getAmount()
                + "\",\"status\":\"pending\",\"mode\":\"" + r.getPaymentMethod().name().toLowerCase()
                + "\",\"redirect_url\":\"" + properties.getPayu().getBaseUrl() + "/_payment\"}";
    }

    private String mockCaptureResponse(GatewayRequest r) {
        return "{\"txnid\":\"" + r.getGatewayTransactionId()
                + "\",\"status\":\"captured\",\"amount\":\"" + r.getOperationAmount() + "\"}";
    }

    private String mockRefundResponse(GatewayRequest r) {
        return "{\"refundId\":\"mock_rfnd\",\"txnid\":\"" + r.getGatewayTransactionId()
                + "\",\"amount\":\"" + r.getOperationAmount() + "\",\"status\":\"queued\"}";
    }
}
