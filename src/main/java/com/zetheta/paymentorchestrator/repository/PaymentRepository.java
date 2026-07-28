package com.zetheta.paymentorchestrator.repository;

import com.zetheta.paymentorchestrator.entity.GatewayType;
import com.zetheta.paymentorchestrator.entity.Payment;
import com.zetheta.paymentorchestrator.entity.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    Optional<Payment> findByOrderId(String orderId);

    Optional<Payment> findByIdempotencyKey(String idempotencyKey);

    List<Payment> findByStatus(PaymentStatus status);

    List<Payment> findByStatusAndRetryCountLessThan(PaymentStatus status, int maxRetries);

    List<Payment> findByGatewayAndStatusAndCreatedAtBefore(GatewayType gateway, PaymentStatus status, Instant before);

    boolean existsByOrderId(String orderId);
}
