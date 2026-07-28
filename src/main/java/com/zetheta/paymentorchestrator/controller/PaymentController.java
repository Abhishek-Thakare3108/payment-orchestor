package com.zetheta.paymentorchestrator.controller;

import com.zetheta.paymentorchestrator.dto.ApiResponse;
import com.zetheta.paymentorchestrator.dto.CaptureRequestDTO;
import com.zetheta.paymentorchestrator.dto.PaymentRequestDTO;
import com.zetheta.paymentorchestrator.dto.PaymentResponseDTO;
import com.zetheta.paymentorchestrator.dto.RefundRequestDTO;
import com.zetheta.paymentorchestrator.dto.RefundResponseDTO;
import com.zetheta.paymentorchestrator.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    /**
     * POST /api/v1/payments
     * Initiates a new payment. Idempotency key is required as a header.
     */
    @PostMapping
    public ResponseEntity<ApiResponse<PaymentResponseDTO>> initiatePayment(
            @RequestHeader("X-Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody PaymentRequestDTO request) {

        request.setIdempotencyKey(idempotencyKey);
        PaymentResponseDTO response = paymentService.initiatePayment(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Payment initiated", response));
    }

    /**
     * GET /api/v1/payments/{id}
     * Retrieves a single payment by its transaction UUID.
     */
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<PaymentResponseDTO>> getPayment(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(paymentService.getPayment(id)));
    }

    /**
     * POST /api/v1/payments/{id}/capture
     * Captures a previously authorised payment (MANUAL capture flow only).
     */
    @PostMapping("/{id}/capture")
    public ResponseEntity<ApiResponse<PaymentResponseDTO>> capturePayment(
            @PathVariable UUID id,
            @RequestHeader("X-Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody(required = false) CaptureRequestDTO request) {

        if (request == null) {
            request = CaptureRequestDTO.builder().idempotencyKey(idempotencyKey).build();
        } else {
            request.setIdempotencyKey(idempotencyKey);
        }

        PaymentResponseDTO response = paymentService.capturePayment(id);
        return ResponseEntity.ok(ApiResponse.ok("Payment captured", response));
    }

    /**
     * POST /api/v1/payments/{id}/refund
     * Initiates a full or partial refund for a captured/settled payment.
     */
    @PostMapping("/{id}/refund")
    public ResponseEntity<ApiResponse<RefundResponseDTO>> refundPayment(
            @PathVariable UUID id,
            @RequestHeader("X-Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody RefundRequestDTO request) {

        request.setIdempotencyKey(idempotencyKey);
        RefundResponseDTO response = paymentService.refundPayment(id, request);
        return ResponseEntity.ok(ApiResponse.ok("Refund initiated", response));
    }

    /**
     * GET /api/v1/payments/history
     * Returns a paginated list of all payments, newest first.
     * Supports Spring Data pagination: ?page=0&size=20&sort=createdAt,desc
     */
    @GetMapping("/history")
    public ResponseEntity<ApiResponse<Page<PaymentResponseDTO>>> getHistory(
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable) {

        return ResponseEntity.ok(ApiResponse.ok(paymentService.getHistory(pageable)));
    }
}
