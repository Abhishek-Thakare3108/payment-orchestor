package com.zetheta.paymentorchestrator.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zetheta.paymentorchestrator.audit.AuditEvent;
import com.zetheta.paymentorchestrator.audit.AuditService;
import com.zetheta.paymentorchestrator.dto.GatewayResponseDTO;
import com.zetheta.paymentorchestrator.dto.PaymentRequestDTO;
import com.zetheta.paymentorchestrator.dto.PaymentResponseDTO;
import com.zetheta.paymentorchestrator.dto.RefundRequestDTO;
import com.zetheta.paymentorchestrator.dto.RefundResponseDTO;
import com.zetheta.paymentorchestrator.entity.*;
import com.zetheta.paymentorchestrator.exception.DuplicatePaymentException;
import com.zetheta.paymentorchestrator.exception.PaymentNotFoundException;
import com.zetheta.paymentorchestrator.exception.IdempotencyConflictException;
import com.zetheta.paymentorchestrator.gateway.GatewayRequest;
import com.zetheta.paymentorchestrator.gateway.PaymentGateway;
import com.zetheta.paymentorchestrator.idempotency.IdempotencyService;
import com.zetheta.paymentorchestrator.repository.PaymentAttemptRepository;
import com.zetheta.paymentorchestrator.repository.RefundRepository;
import com.zetheta.paymentorchestrator.repository.TransactionRepository;
import com.zetheta.paymentorchestrator.routing.GatewayRouter;
import com.zetheta.paymentorchestrator.routing.RoutingContext;
import com.zetheta.paymentorchestrator.state.PaymentStateMachine;
import com.zetheta.paymentorchestrator.state.TransitionEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
@Slf4j
public class PaymentService {

    private final TransactionRepository    transactionRepository;
    private final PaymentAttemptRepository attemptRepository;
    private final RefundRepository         refundRepository;
    private final GatewayRouter            gatewayRouter;
    private final PaymentStateMachine      stateMachine;
    private final IdempotencyService       idempotencyService;
    private final AuditService             auditService;
    private final ObjectMapper             objectMapper;

    public PaymentService(TransactionRepository transactionRepository,
                          PaymentAttemptRepository attemptRepository,
                          RefundRepository refundRepository,
                          GatewayRouter gatewayRouter,
                          PaymentStateMachine stateMachine,
                          IdempotencyService idempotencyService,
                          AuditService auditService,
                          ObjectMapper objectMapper) {
        this.transactionRepository = transactionRepository;
        this.attemptRepository     = attemptRepository;
        this.refundRepository      = refundRepository;
        this.gatewayRouter         = gatewayRouter;
        this.stateMachine          = stateMachine;
        this.idempotencyService    = idempotencyService;
        this.auditService          = auditService;
        this.objectMapper          = objectMapper;
    }

    // ── Initiate ──────────────────────────────────────────────────────────────

    @Transactional
    public PaymentResponseDTO initiatePayment(PaymentRequestDTO request) {
        // Idempotency check — short-circuits with cached response on SUCCEEDED,
        // allows retry on FAILED, blocks on IN_PROGRESS, rejects on hash mismatch.
        Optional<String> cached = idempotencyService.checkAndLock(request.getIdempotencyKey(), request);
        if (cached.isPresent()) {
            return deserialize(cached.get(), PaymentResponseDTO.class);
        }

        if (transactionRepository.existsByOrderId(request.getOrderId())) {
            idempotencyService.markFailed(request.getIdempotencyKey());
            throw new DuplicatePaymentException(
                    "Transaction already exists for orderId: " + request.getOrderId());
        }

        Transaction transaction;
        PaymentResponseDTO response;
        try {
            transaction = buildTransaction(request);
            transaction = transactionRepository.save(transaction);

            auditService.record(
                    AuditEvent.systemAction(transaction, "PAYMENT_CREATED", "system"));

            // CREATED → ROUTE_SELECTED
            stateMachine.transition(transaction, TransitionEvent.GATEWAY_ROUTE_SELECTED);
            transaction = reload(transaction.getId());

            PaymentGateway gateway = selectGateway(transaction, Set.of());

            // ROUTE_SELECTED → AUTH_INITIATED
            stateMachine.transition(transaction, TransitionEvent.AUTH_REQUESTED);
            transaction = reload(transaction.getId());

            PaymentAttempt attempt = createAttempt(transaction, gateway.getGatewayName());

            GatewayRequest gatewayRequest = buildGatewayRequest(transaction, attempt);
            Instant sentAt = Instant.now();
            GatewayResponseDTO gatewayResponse = gateway.authorize(gatewayRequest);
            long latencyMs = Instant.now().toEpochMilli() - sentAt.toEpochMilli();

            updateAttempt(attempt, gatewayResponse, sentAt, latencyMs);

            transaction = applyAuthResponse(transaction, gatewayResponse, gateway.getGatewayName());

            // For IMMEDIATE capture: if authorised, proceed to capture
            if (request.getCaptureMethod() == PaymentRequestDTO.CaptureMethod.IMMEDIATE
                    && gatewayResponse.isSuccess()
                    && transaction.getInternalState() == TransactionState.AUTHORISED) {
                transaction = capture(transaction, attempt, gateway);
            }

            response = toResponse(transaction);

            auditService.record(
                    AuditEvent.builder()
                            .transaction(transaction)
                            .action("PAYMENT_PROCESSED")
                            .performedBy("system")
                            .toStatus(transaction.getStatus())
                            .gateway(gateway.getGatewayName())
                            .gatewayResponse(gatewayResponse.getErrorMessage())
                            .build()
            );

        } catch (Exception ex) {
            idempotencyService.markFailed(request.getIdempotencyKey());
            throw ex;
        }

        // Committed in a separate transaction so it survives any outer rollback
        idempotencyService.markSucceeded(request.getIdempotencyKey(), transaction, response);
        return response;
    }

    // ── Get ───────────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public PaymentResponseDTO getPayment(UUID transactionId) {
        return toResponse(findOrThrow(transactionId));
    }

    @Transactional(readOnly = true)
    public PaymentResponseDTO getPaymentByOrderId(String orderId) {
        return toResponse(transactionRepository.findByOrderId(orderId)
                .orElseThrow(() -> new PaymentNotFoundException("Transaction not found for orderId: " + orderId)));
    }

    @Transactional(readOnly = true)
    public Page<PaymentResponseDTO> getHistory(Pageable pageable) {
        return transactionRepository.findAll(pageable).map(this::toResponse);
    }

    // ── Refund ────────────────────────────────────────────────────────────────

    @Transactional
    public RefundResponseDTO refundPayment(UUID transactionId, RefundRequestDTO request) {
        Transaction transaction = findOrThrow(transactionId);

        if (!transaction.getStatus().isRefundable()) {
            throw new IllegalStateException(
                    "Transaction is not refundable in status: " + transaction.getStatus());
        }

        PaymentAttempt successfulAttempt = attemptRepository
                .findSuccessfulAttemptByTransactionId(transactionId)
                .orElseThrow(() -> new IllegalStateException(
                        "No successful attempt found for transaction: " + transactionId));

        BigDecimal refundAmount = request.getRefundAmount() != null
                ? request.getRefundAmount().getAmount()
                : transaction.getAmount();

        BigDecimal alreadyRefunded = refundRepository.sumRefundedAmountByTransactionId(transactionId);
        if (refundAmount.add(alreadyRefunded).compareTo(transaction.getAmount()) > 0) {
            throw new IllegalArgumentException(
                    "Refund amount exceeds remaining refundable balance");
        }

        PaymentGateway gateway = gatewayRouter.getByName(successfulAttempt.getGateway());

        Refund refund = Refund.builder()
                .transaction(transaction)
                .paymentAttempt(successfulAttempt)
                .amount(refundAmount)
                .currency(transaction.getCurrency())
                .status(RefundStatus.PROCESSING)
                .gateway(gateway.getGatewayName())
                .reason(request.getReason() != null ? request.getReason().name() : null)
                .initiatedBy("system")
                .build();
        refund = refundRepository.save(refund);

        GatewayRequest refundRequest = GatewayRequest.builder()
                .transactionId(transaction.getId())
                .attemptId(successfulAttempt.getId())
                .orderId(transaction.getOrderId())
                .idempotencyKey(request.getIdempotencyKey())
                .amount(transaction.getAmount())
                .currency(transaction.getCurrency())
                .paymentMethod(transaction.getPaymentMethod())
                .gatewayTransactionId(successfulAttempt.getGatewayTransactionId())
                .gatewayReferenceId(successfulAttempt.getGatewayReferenceId())
                .operationAmount(refundAmount)
                .refundReason(refund.getReason())
                .targetGateway(gateway.getGatewayName())
                .attemptNumber(successfulAttempt.getAttemptNumber())
                .build();

        GatewayResponseDTO gatewayResponse = gateway.refund(refundRequest);

        refund.setStatus(gatewayResponse.isSuccess() ? RefundStatus.SUCCESS : RefundStatus.FAILED);
        refund.setGatewayRefundId(gatewayResponse.getGatewayTransactionId());
        refund.setGatewayRawResponse(gatewayResponse.getRawResponse());
        refund.setErrorCode(gatewayResponse.getErrorCode());
        refund.setErrorMessage(gatewayResponse.getErrorMessage());
        if (gatewayResponse.isSuccess()) {
            refund.setProcessedAt(Instant.now());
        }
        refund = refundRepository.save(refund);

        if (gatewayResponse.isSuccess()) {
            stateMachine.transition(transaction, TransitionEvent.REFUND_REQUESTED);
            transaction = reload(transactionId);
            stateMachine.transition(transaction, TransitionEvent.REFUND_SUCCESS);
        }

        auditService.record(
                AuditEvent.builder()
                        .transaction(reload(transactionId))
                        .action("REFUND_" + refund.getStatus().name())
                        .performedBy("system")
                        .gateway(gateway.getGatewayName())
                        .gatewayResponse(gatewayResponse.getRawResponse())
                        .metadata(gatewayResponse.getErrorMessage())
                        .build()
        );

        return toRefundResponse(refund, transaction);
    }

    // ── Capture ───────────────────────────────────────────────────────────────

    @Transactional
    public PaymentResponseDTO capturePayment(UUID transactionId) {
        Transaction transaction = findOrThrow(transactionId);
        if (transaction.getInternalState() != TransactionState.AUTHORISED) {
            throw new IllegalStateException("Transaction is not in AUTHORISED state: " + transactionId);
        }

        PaymentAttempt lastAttempt = attemptRepository
                .findLatestByTransactionId(transactionId)
                .orElseThrow(() -> new IllegalStateException("No attempt found for transaction: " + transactionId));

        PaymentGateway gateway = gatewayRouter.getByName(transaction.getSuccessfulGateway() != null
                ? transaction.getSuccessfulGateway()
                : lastAttempt.getGateway());

        transaction = capture(transaction, lastAttempt, gateway);
        return toResponse(transaction);
    }

    // ── Private orchestration helpers ─────────────────────────────────────────

    private Transaction capture(Transaction transaction, PaymentAttempt authAttempt, PaymentGateway gateway) {
        stateMachine.transition(transaction, TransitionEvent.CAPTURE_REQUESTED);
        transaction = reload(transaction.getId());

        GatewayRequest captureRequest = GatewayRequest.builder()
                .transactionId(transaction.getId())
                .attemptId(authAttempt.getId())
                .orderId(transaction.getOrderId())
                .idempotencyKey(transaction.getIdempotencyKey())
                .amount(transaction.getAmount())
                .currency(transaction.getCurrency())
                .paymentMethod(transaction.getPaymentMethod())
                .gatewayTransactionId(authAttempt.getGatewayTransactionId())
                .gatewayReferenceId(authAttempt.getGatewayReferenceId())
                .targetGateway(gateway.getGatewayName())
                .attemptNumber(authAttempt.getAttemptNumber())
                .build();

        Instant sentAt = Instant.now();
        GatewayResponseDTO captureResponse = gateway.capture(captureRequest);
        long latencyMs = Instant.now().toEpochMilli() - sentAt.toEpochMilli();

        updateAttempt(authAttempt, captureResponse, sentAt, latencyMs);

        TransitionEvent captureEvent = captureResponse.isSuccess()
                ? TransitionEvent.CAPTURE_SUCCESS
                : TransitionEvent.CAPTURE_FAILURE;

        stateMachine.transition(transaction, captureEvent);
        transaction = reload(transaction.getId());

        if (captureResponse.isSuccess()) {
            transaction.setSuccessfulGateway(gateway.getGatewayName());
            transaction.setGatewayTransactionId(captureResponse.getGatewayTransactionId());
            transaction = transactionRepository.save(transaction);
        }

        auditService.record(
                AuditEvent.builder()
                        .transaction(transaction)
                        .action("CAPTURE_" + (captureResponse.isSuccess() ? "SUCCESS" : "FAILED"))
                        .performedBy("system")
                        .gateway(gateway.getGatewayName())
                        .gatewayResponse(captureResponse.getRawResponse())
                        .metadata(captureResponse.getErrorMessage())
                        .build()
        );

        return transaction;
    }

    private Transaction applyAuthResponse(Transaction transaction, GatewayResponseDTO response, GatewayName gatewayName) {
        TransitionEvent event;
        if (response.isSuccess()) {
            event = TransitionEvent.AUTH_SUCCESS;
        } else if (response.isRetryable()) {
            event = TransitionEvent.AUTH_TIMED_OUT;
        } else {
            event = TransitionEvent.AUTH_FAILURE;
        }

        stateMachine.transition(transaction, event);
        transaction = reload(transaction.getId());

        if (response.isSuccess()) {
            transaction.setSuccessfulGateway(gatewayName);
            transaction.setGatewayTransactionId(response.getGatewayTransactionId());
            transaction = transactionRepository.save(transaction);
        } else if (!response.isSuccess()) {
            transaction.setFailureReason(response.getErrorMessage());
            transaction = transactionRepository.save(transaction);
        }

        return transaction;
    }



    private Transaction buildTransaction(PaymentRequestDTO request) {
        return Transaction.builder()
                .orderId(request.getOrderId())
                .idempotencyKey(request.getIdempotencyKey())
                .amount(request.getMoney().getAmount())
                .currency(request.getMoney().getCurrency())
                .paymentMethod(request.getPaymentMethod())
                .status(PaymentStatus.INITIATED)
                .internalState(TransactionState.CREATED)
                .customerId(request.getCustomerId())
                .customerEmail(request.getCustomerEmail())
                .description(request.getDescription())
                .retryCount(0)
                .build();
    }

    private PaymentGateway selectGateway(Transaction transaction, Set<GatewayName> excluded) {
        RoutingContext context = RoutingContext.builder()
                .transactionId(transaction.getId())
                .amount(transaction.getAmount())
                .currency(transaction.getCurrency())
                .paymentMethod(transaction.getPaymentMethod())
                .preferredGateway(null)
                .excludedGateways(excluded)
                .build();
        return gatewayRouter.route(context);
    }

    private PaymentAttempt createAttempt(Transaction transaction, GatewayName gateway) {
        int attemptNumber = attemptRepository.countByTransactionId(transaction.getId()) + 1;
        PaymentAttempt attempt = PaymentAttempt.builder()
                .transaction(transaction)
                .attemptNumber(attemptNumber)
                .gateway(gateway)
                .status(AttemptStatus.SENT)
                .amount(transaction.getAmount())
                .currency(transaction.getCurrency())
                .sentAt(Instant.now())
                .build();
        return attemptRepository.save(attempt);
    }

    private GatewayRequest buildGatewayRequest(Transaction transaction, PaymentAttempt attempt) {
        return GatewayRequest.builder()
                .transactionId(transaction.getId())
                .attemptId(attempt.getId())
                .orderId(transaction.getOrderId())
                .idempotencyKey(transaction.getIdempotencyKey())
                .amount(transaction.getAmount())
                .currency(transaction.getCurrency())
                .paymentMethod(transaction.getPaymentMethod())
                .customerId(transaction.getCustomerId())
                .customerEmail(transaction.getCustomerEmail())
                .targetGateway(attempt.getGateway())
                .attemptNumber(attempt.getAttemptNumber())
                .build();
    }

    private void updateAttempt(PaymentAttempt attempt, GatewayResponseDTO response, Instant sentAt, long latencyMs) {
        attempt.setStatus(response.isSuccess() ? AttemptStatus.SUCCESS : AttemptStatus.FAILED);
        attempt.setGatewayTransactionId(response.getGatewayTransactionId());
        attempt.setGatewayReferenceId(response.getGatewayReferenceId());
        attempt.setGatewayRawResponse(response.getRawResponse());
        attempt.setErrorCode(response.getErrorCode());
        attempt.setErrorMessage(response.getErrorMessage());
        attempt.setRetryable(response.isRetryable());
        attempt.setSentAt(sentAt);
        attempt.setRespondedAt(response.getRespondedAt() != null ? response.getRespondedAt() : Instant.now());
        attempt.setLatencyMs(latencyMs);
        attemptRepository.save(attempt);
    }

    private PaymentResponseDTO toResponse(Transaction t) {
        PaymentResponseDTO.NextActionDTO nextAction = null;
        // Derive next action from the latest attempt if status requires customer action
        if (t.getStatus().requiresCustomerAction()) {
            PaymentAttempt latest = attemptRepository.findLatestByTransactionId(t.getId()).orElse(null);
            if (latest != null && latest.getGatewayRawResponse() != null) {
                // Raw response may contain redirect URL — surface it as-is for now
                nextAction = PaymentResponseDTO.NextActionDTO.builder()
                        .type("redirect_to_url")
                        .build();
            }
        }

        return PaymentResponseDTO.builder()
                .transactionId(t.getId())
                .orderId(t.getOrderId())
                .amount(t.getAmount())
                .currency(t.getCurrency())
                .status(t.getStatus())
                .statusDisplayName(t.getStatus().getDisplayName())
                .paymentMethod(t.getPaymentMethod())
                .gateway(t.getSuccessfulGateway())
                .gatewayTransactionId(t.getGatewayTransactionId())
                .attemptCount(attemptRepository.countByTransactionId(t.getId()))
                .customerId(t.getCustomerId())
                .customerEmail(t.getCustomerEmail())
                .failureReason(t.getFailureReason())
                .nextAction(nextAction)
                .createdAt(t.getCreatedAt())
                .updatedAt(t.getUpdatedAt())
                .processedAt(t.getProcessedAt())
                .expiresAt(t.getExpiresAt())
                .build();
    }

    private Transaction findOrThrow(UUID id) {
        return transactionRepository.findById(id)
                .orElseThrow(() -> new PaymentNotFoundException("Transaction not found: " + id));
    }

    private Transaction reload(UUID id) {
        return transactionRepository.findById(id)
                .orElseThrow(() -> new IllegalStateException("Transaction disappeared after save: " + id));
    }

    private RefundResponseDTO toRefundResponse(Refund refund, Transaction transaction) {
        return RefundResponseDTO.builder()
                .refundId(refund.getId())
                .transactionId(transaction.getId())
                .orderId(transaction.getOrderId())
                .refundAmount(refund.getAmount())
                .originalAmount(transaction.getAmount())
                .currency(refund.getCurrency())
                .status(refund.getStatus())
                .statusDisplayName(refund.getStatus().getDisplayName())
                .gateway(refund.getGateway())
                .gatewayRefundId(refund.getGatewayRefundId())
                .errorCode(refund.getErrorCode())
                .errorMessage(refund.getErrorMessage())
                .reason(refund.getReason())
                .initiatedBy(refund.getInitiatedBy())
                .createdAt(refund.getCreatedAt())
                .updatedAt(refund.getUpdatedAt())
                .processedAt(refund.getProcessedAt())
                .build();
    }

    private String serialize(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            return value.toString();
        }
    }

    private <T> T deserialize(String json, Class<T> type) {
        try {
            return objectMapper.readValue(json, type);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to deserialize cached idempotency response", e);
        }
    }
}
