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

/**
 * UPI gateway adapter.
 *
 * UPI flow:
 *   authorize() → sends a collect request to the customer's VPA.
 *                 Returns REQUIRES_ACTION — customer must approve on their UPI app.
 *   capture()   → called after the customer approves; confirms the debit.
 *   refund()    → initiates a credit back to the customer's VPA.
 *   fetchStatus() → polls NPCI for the current transaction status.
 *
 * UPI does not support non-UPI payment methods — returns a failure response
 * for any unsupported method rather than throwing an exception.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class UPIGateway implements PaymentGateway {

    private final GatewayProperties properties;

    private static final Set<PaymentMethod> SUPPORTED = Set.of(
        PaymentMethod.UPI_COLLECT,
        PaymentMethod.UPI_INTENT,
        PaymentMethod.UPI_QR
    );

    @Override
    public GatewayName getGatewayName() {
        return GatewayName.PHONEPE; // represents the UPI rail (PhonePe/NPCI)
    }

    @Override
    public Set<PaymentMethod> supportedPaymentMethods() {
        return SUPPORTED;
    }

    @Override
    public GatewayResponseDTO authorize(GatewayRequest request) {
        log.info("[UPI] authorize | orderId={} method={} amount={} {}",
                request.getOrderId(), request.getPaymentMethod(),
                request.getAmount(), request.getCurrency());

        if (!SUPPORTED.contains(request.getPaymentMethod())) {
            return unsupportedMethodResponse(request);
        }

        long sentAt = System.currentTimeMillis();
        String txnId = "upi_" + UUID.randomUUID().toString().replace("-", "").substring(0, 20);
        String rrn   = "RRN" + System.currentTimeMillis();

        if (request.getPaymentMethod() == PaymentMethod.UPI_INTENT) {
            // Intent flow — deep-link opens the customer's UPI app directly
            return GatewayResponseDTO.builder()
                    .gatewayName(getGatewayName())
                    .success(true)
                    .paymentStatus(PaymentStatus.REQUIRES_ACTION)
                    .attemptStatus(AttemptStatus.SENT)
                    .gatewayTransactionId(txnId)
                    .gatewayReferenceId(rrn)
                    .rawResponse(mockIntentResponse(request, txnId, rrn))
                    .nextAction(GatewayResponseDTO.NextActionDTO.builder()
                            .type("upi_intent")
                            .redirectUrl("upi://pay?pa=" + properties.getUpi().getVpa()
                                    + "&pn=Merchant&am=" + request.getAmount()
                                    + "&cu=" + request.getCurrency()
                                    + "&tn=" + request.getOrderId()
                                    + "&tr=" + txnId)
                            .expiresAt(Instant.now().plus(10, ChronoUnit.MINUTES))
                            .build())
                    .respondedAt(Instant.now())
                    .latencyMs(System.currentTimeMillis() - sentAt)
                    .build();
        }

        if (request.getPaymentMethod() == PaymentMethod.UPI_QR) {
            // QR flow — return a QR code payload the merchant renders
            return GatewayResponseDTO.builder()
                    .gatewayName(getGatewayName())
                    .success(true)
                    .paymentStatus(PaymentStatus.REQUIRES_ACTION)
                    .attemptStatus(AttemptStatus.SENT)
                    .gatewayTransactionId(txnId)
                    .gatewayReferenceId(rrn)
                    .rawResponse(mockQrResponse(request, txnId, rrn))
                    .nextAction(GatewayResponseDTO.NextActionDTO.builder()
                            .type("upi_qr")
                            .redirectUrl("upi://pay?pa=" + properties.getUpi().getVpa()
                                    + "&am=" + request.getAmount()
                                    + "&tr=" + txnId)
                            .expiresAt(Instant.now().plus(10, ChronoUnit.MINUTES))
                            .build())
                    .respondedAt(Instant.now())
                    .latencyMs(System.currentTimeMillis() - sentAt)
                    .build();
        }

        // UPI Collect — push notification to customer's registered VPA
        return GatewayResponseDTO.builder()
                .gatewayName(getGatewayName())
                .success(true)
                .paymentStatus(PaymentStatus.REQUIRES_ACTION)
                .attemptStatus(AttemptStatus.SENT)
                .gatewayTransactionId(txnId)
                .gatewayReferenceId(rrn)
                .rawResponse(mockCollectResponse(request, txnId, rrn))
                .nextAction(GatewayResponseDTO.NextActionDTO.builder()
                        .type("upi_collect")
                        .redirectUrl(null) // customer approves on their UPI app — no redirect
                        .expiresAt(Instant.now().plus(10, ChronoUnit.MINUTES))
                        .build())
                .respondedAt(Instant.now())
                .latencyMs(System.currentTimeMillis() - sentAt)
                .build();
    }

    @Override
    public GatewayResponseDTO capture(GatewayRequest request) {
        log.info("[UPI] capture | txnId={}", request.getGatewayTransactionId());

        // UPI debit is confirmed asynchronously via webhook after customer approval.
        // This capture() call represents the orchestrator acknowledging the webhook confirmation.
        long sentAt = System.currentTimeMillis();

        return GatewayResponseDTO.builder()
                .gatewayName(getGatewayName())
                .success(true)
                .paymentStatus(PaymentStatus.CAPTURED)
                .attemptStatus(AttemptStatus.SUCCESS)
                .gatewayTransactionId(request.getGatewayTransactionId())
                .gatewayReferenceId(request.getGatewayReferenceId())
                .rawResponse("{\"txnId\":\"" + request.getGatewayTransactionId()
                        + "\",\"rrn\":\"" + request.getGatewayReferenceId()
                        + "\",\"status\":\"SUCCESS\",\"responseCode\":\"00\"}")
                .respondedAt(Instant.now())
                .latencyMs(System.currentTimeMillis() - sentAt)
                .build();
    }

    @Override
    public GatewayResponseDTO refund(GatewayRequest request) {
        log.info("[UPI] refund | txnId={} amount={}", request.getGatewayTransactionId(), request.getOperationAmount());

        long sentAt = System.currentTimeMillis();
        String refundTxnId = "upi_rfnd_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);

        return GatewayResponseDTO.builder()
                .gatewayName(getGatewayName())
                .success(true)
                .paymentStatus(PaymentStatus.REFUNDED)
                .attemptStatus(AttemptStatus.SUCCESS)
                .gatewayTransactionId(refundTxnId)
                .gatewayReferenceId(request.getGatewayTransactionId())
                .rawResponse("{\"refundTxnId\":\"" + refundTxnId
                        + "\",\"originalTxnId\":\"" + request.getGatewayTransactionId()
                        + "\",\"amount\":\"" + request.getOperationAmount()
                        + "\",\"status\":\"PENDING\",\"message\":\"Refund initiated\"}")
                .respondedAt(Instant.now())
                .latencyMs(System.currentTimeMillis() - sentAt)
                .build();
    }

    @Override
    public GatewayResponseDTO fetchStatus(GatewayRequest request) {
        log.info("[UPI] fetchStatus | txnId={}", request.getGatewayTransactionId());

        long sentAt = System.currentTimeMillis();

        return GatewayResponseDTO.builder()
                .gatewayName(getGatewayName())
                .success(true)
                .paymentStatus(PaymentStatus.CAPTURED)
                .attemptStatus(AttemptStatus.SUCCESS)
                .gatewayTransactionId(request.getGatewayTransactionId())
                .rawResponse("{\"txnId\":\"" + request.getGatewayTransactionId()
                        + "\",\"status\":\"SUCCESS\",\"responseCode\":\"00\","
                        + "\"rrn\":\"" + request.getGatewayReferenceId() + "\"}")
                .respondedAt(Instant.now())
                .latencyMs(System.currentTimeMillis() - sentAt)
                .build();
    }

    @Override
    public boolean isHealthy() {
        return true;
    }

    // ── Mock response builders ────────────────────────────────────────────────

    private GatewayResponseDTO unsupportedMethodResponse(GatewayRequest r) {
        return GatewayResponseDTO.builder()
                .gatewayName(getGatewayName())
                .success(false)
                .paymentStatus(PaymentStatus.FAILED)
                .attemptStatus(AttemptStatus.FAILED)
                .errorCode("UNSUPPORTED_PAYMENT_METHOD")
                .errorMessage("UPI gateway does not support payment method: " + r.getPaymentMethod())
                .retryable(false)
                .respondedAt(Instant.now())
                .latencyMs(0L)
                .build();
    }

    private String mockCollectResponse(GatewayRequest r, String txnId, String rrn) {
        return "{\"txnId\":\"" + txnId + "\",\"rrn\":\"" + rrn
                + "\",\"amount\":\"" + r.getAmount()
                + "\",\"vpa\":\"customer@upi\",\"merchantVpa\":\"" + properties.getUpi().getVpa()
                + "\",\"status\":\"PENDING\",\"type\":\"COLLECT\"}";
    }

    private String mockIntentResponse(GatewayRequest r, String txnId, String rrn) {
        return "{\"txnId\":\"" + txnId + "\",\"rrn\":\"" + rrn
                + "\",\"amount\":\"" + r.getAmount()
                + "\",\"merchantVpa\":\"" + properties.getUpi().getVpa()
                + "\",\"status\":\"PENDING\",\"type\":\"INTENT\"}";
    }

    private String mockQrResponse(GatewayRequest r, String txnId, String rrn) {
        return "{\"txnId\":\"" + txnId + "\",\"rrn\":\"" + rrn
                + "\",\"amount\":\"" + r.getAmount()
                + "\",\"merchantVpa\":\"" + properties.getUpi().getVpa()
                + "\",\"status\":\"PENDING\",\"type\":\"QR\"}";
    }
}
