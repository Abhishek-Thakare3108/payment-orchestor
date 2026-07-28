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
public class RazorpayGateway implements PaymentGateway {

    private final GatewayProperties properties;

    private static final Set<PaymentMethod> SUPPORTED = Set.of(
        PaymentMethod.CREDIT_CARD,
        PaymentMethod.DEBIT_CARD,
        PaymentMethod.UPI_COLLECT,
        PaymentMethod.UPI_INTENT,
        PaymentMethod.UPI_QR,
        PaymentMethod.NET_BANKING,
        PaymentMethod.WALLET,
        PaymentMethod.PAYTM_WALLET,
        PaymentMethod.PHONEPE_WALLET,
        PaymentMethod.EMI,
        PaymentMethod.BNPL
    );

    @Override
    public GatewayName getGatewayName() {
        return GatewayName.RAZORPAY;
    }

    @Override
    public Set<PaymentMethod> supportedPaymentMethods() {
        return SUPPORTED;
    }

    @Override
    public GatewayResponseDTO authorize(GatewayRequest request) {
        log.info("[Razorpay] authorize | orderId={} method={} amount={} {}",
                request.getOrderId(), request.getPaymentMethod(),
                request.getAmount(), request.getCurrency());

        long sentAt = System.currentTimeMillis();

        // UPI collect requires customer action before funds are reserved
        if (request.getPaymentMethod().isUpi()) {
            return GatewayResponseDTO.builder()
                    .gatewayName(GatewayName.RAZORPAY)
                    .success(true)
                    .paymentStatus(PaymentStatus.REQUIRES_ACTION)
                    .attemptStatus(AttemptStatus.SENT)
                    .gatewayTransactionId("rzp_pay_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14))
                    .gatewayReferenceId("rzp_order_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14))
                    .rawResponse(mockUpiAuthorizeResponse(request))
                    .nextAction(GatewayResponseDTO.NextActionDTO.builder()
                            .type("upi_collect")
                            .redirectUrl("upi://pay?pa=" + request.getCustomerEmail() + "&pn=Merchant&am=" + request.getAmount())
                            .expiresAt(Instant.now().plus(10, ChronoUnit.MINUTES))
                            .build())
                    .respondedAt(Instant.now())
                    .latencyMs(System.currentTimeMillis() - sentAt)
                    .build();
        }

        // Card / net-banking / wallet — immediate authorisation
        return GatewayResponseDTO.builder()
                .gatewayName(GatewayName.RAZORPAY)
                .success(true)
                .paymentStatus(PaymentStatus.AUTHORIZED)
                .attemptStatus(AttemptStatus.SUCCESS)
                .gatewayTransactionId("rzp_pay_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14))
                .gatewayReferenceId("rzp_order_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14))
                .rawResponse(mockAuthorizeResponse(request))
                .respondedAt(Instant.now())
                .latencyMs(System.currentTimeMillis() - sentAt)
                .build();
    }

    @Override
    public GatewayResponseDTO capture(GatewayRequest request) {
        log.info("[Razorpay] capture | gatewayTxnId={} amount={} {}",
                request.getGatewayTransactionId(), request.getOperationAmount(), request.getCurrency());

        long sentAt = System.currentTimeMillis();

        return GatewayResponseDTO.builder()
                .gatewayName(GatewayName.RAZORPAY)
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
        log.info("[Razorpay] refund | gatewayTxnId={} amount={} reason={}",
                request.getGatewayTransactionId(), request.getOperationAmount(), request.getRefundReason());

        long sentAt = System.currentTimeMillis();

        return GatewayResponseDTO.builder()
                .gatewayName(GatewayName.RAZORPAY)
                .success(true)
                .paymentStatus(PaymentStatus.REFUNDED)
                .attemptStatus(AttemptStatus.SUCCESS)
                .gatewayTransactionId("rzp_rfnd_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14))
                .gatewayReferenceId(request.getGatewayTransactionId())
                .rawResponse(mockRefundResponse(request))
                .respondedAt(Instant.now())
                .latencyMs(System.currentTimeMillis() - sentAt)
                .build();
    }

    @Override
    public GatewayResponseDTO fetchStatus(GatewayRequest request) {
        log.info("[Razorpay] fetchStatus | gatewayTxnId={}", request.getGatewayTransactionId());

        long sentAt = System.currentTimeMillis();

        return GatewayResponseDTO.builder()
                .gatewayName(GatewayName.RAZORPAY)
                .success(true)
                .paymentStatus(PaymentStatus.CAPTURED)
                .attemptStatus(AttemptStatus.SUCCESS)
                .gatewayTransactionId(request.getGatewayTransactionId())
                .rawResponse("{\"id\":\"" + request.getGatewayTransactionId() + "\",\"status\":\"captured\"}")
                .respondedAt(Instant.now())
                .latencyMs(System.currentTimeMillis() - sentAt)
                .build();
    }

    @Override
    public boolean isHealthy() {
        return true;
    }

    // ── Mock response builders ────────────────────────────────────────────────

    private String mockAuthorizeResponse(GatewayRequest r) {
        return "{\"id\":\"rzp_pay_mock\",\"entity\":\"payment\",\"amount\":" + r.getAmount().movePointRight(2).intValue()
                + ",\"currency\":\"" + r.getCurrency() + "\",\"status\":\"authorized\","
                + "\"order_id\":\"" + r.getOrderId() + "\",\"method\":\"" + r.getPaymentMethod().name().toLowerCase() + "\"}";
    }

    private String mockUpiAuthorizeResponse(GatewayRequest r) {
        return "{\"id\":\"rzp_pay_mock\",\"entity\":\"payment\",\"amount\":" + r.getAmount().movePointRight(2).intValue()
                + ",\"currency\":\"" + r.getCurrency() + "\",\"status\":\"created\","
                + "\"order_id\":\"" + r.getOrderId() + "\",\"method\":\"upi\",\"vpa\":\"customer@upi\"}";
    }

    private String mockCaptureResponse(GatewayRequest r) {
        return "{\"id\":\"" + r.getGatewayTransactionId() + "\",\"entity\":\"payment\","
                + "\"amount\":" + (r.getOperationAmount() != null ? r.getOperationAmount().movePointRight(2).intValue() : 0)
                + ",\"status\":\"captured\"}";
    }

    private String mockRefundResponse(GatewayRequest r) {
        return "{\"id\":\"rzp_rfnd_mock\",\"entity\":\"refund\","
                + "\"amount\":" + (r.getOperationAmount() != null ? r.getOperationAmount().movePointRight(2).intValue() : 0)
                + ",\"payment_id\":\"" + r.getGatewayTransactionId() + "\",\"status\":\"processed\"}";
    }
}
