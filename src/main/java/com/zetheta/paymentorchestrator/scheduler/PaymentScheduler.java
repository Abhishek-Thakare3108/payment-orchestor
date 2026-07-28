package com.zetheta.paymentorchestrator.scheduler;

import com.zetheta.paymentorchestrator.idempotency.IdempotencyService;
import com.zetheta.paymentorchestrator.reconciliation.ReconciliationService;
import com.zetheta.paymentorchestrator.webhook.WebhookService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentScheduler {

    private final ReconciliationService reconciliationService;
    private final IdempotencyService idempotencyService;
    private final WebhookService webhookService;

    @Scheduled(fixedDelayString = "PT5M")
    public void reconcileStuckPayments() {
        log.info("Running stuck payment reconciliation");
        reconciliationService.findStuckPayments();
    }

    @Scheduled(cron = "0 0 2 * * *")
    public void purgeExpiredIdempotencyKeys() {
        log.info("Purging expired idempotency keys");
        idempotencyService.purgeExpired();
    }

    @Scheduled(fixedDelayString = "PT1M")
    public void processUnprocessedWebhooks() {
        webhookService.processUnprocessed();
    }
}
