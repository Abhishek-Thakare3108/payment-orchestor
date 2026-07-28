package com.zetheta.paymentorchestrator.reconciliation;

import com.zetheta.paymentorchestrator.entity.Payment;
import com.zetheta.paymentorchestrator.entity.PaymentStatus;
import com.zetheta.paymentorchestrator.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReconciliationService {

    private final PaymentRepository paymentRepository;

    public List<Payment> findStuckPayments() {
        Instant threshold = Instant.now().minus(30, ChronoUnit.MINUTES);
        List<Payment> stuck = paymentRepository
                .findByGatewayAndStatusAndCreatedAtBefore(null, PaymentStatus.PROCESSING, threshold);
        if (!stuck.isEmpty()) {
            log.warn("Found {} stuck payments in PROCESSING state", stuck.size());
        }
        return stuck;
    }

    public List<Payment> findFailedRetryable(int maxRetries) {
        return paymentRepository.findByStatusAndRetryCountLessThan(PaymentStatus.FAILED, maxRetries);
    }
}
