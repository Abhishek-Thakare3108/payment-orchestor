package com.zetheta.paymentorchestrator.repository;

import com.zetheta.paymentorchestrator.entity.WebhookEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface WebhookEventRepository extends JpaRepository<WebhookEvent, UUID> {

    List<WebhookEvent> findByProcessedFalseOrderByReceivedAtAsc();
}
