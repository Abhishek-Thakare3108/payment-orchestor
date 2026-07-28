package com.zetheta.paymentorchestrator.webhook;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zetheta.paymentorchestrator.audit.AuditEvent;
import com.zetheta.paymentorchestrator.audit.AuditService;
import com.zetheta.paymentorchestrator.config.GatewayProperties;
import com.zetheta.paymentorchestrator.entity.GatewayName;
import com.zetheta.paymentorchestrator.entity.ProcessedWebhookEvent;
import com.zetheta.paymentorchestrator.entity.Transaction;
import com.zetheta.paymentorchestrator.entity.WebhookEventType;
import com.zetheta.paymentorchestrator.exception.WebhookSignatureException;
import com.zetheta.paymentorchestrator.repository.ProcessedWebhookEventRepository;
import com.zetheta.paymentorchestrator.repository.TransactionRepository;
import com.zetheta.paymentorchestrator.state.PaymentStateMachine;
import com.zetheta.paymentorchestrator.state.TransitionEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Slf4j
public class WebhookService {

    private final ProcessedWebhookEventRepository eventRepository;
    private final TransactionRepository           transactionRepository;
    private final PaymentStateMachine             stateMachine;
    private final AuditService                    auditService;
    private final WebhookEventMapper              eventMapper;
    private final GatewayProperties               gatewayProperties;
    private final ObjectMapper                    objectMapper;
    private final Map<GatewayName, WebhookSignatureVerifier> verifiers;

    public WebhookService(ProcessedWebhookEventRepository eventRepository,
                          TransactionRepository transactionRepository,
                          PaymentStateMachine stateMachine,
                          AuditService auditService,
                          WebhookEventMapper eventMapper,
                          GatewayProperties gatewayProperties,
                          ObjectMapper objectMapper,
                          List<WebhookSignatureVerifier> verifierList) {
        this.eventRepository       = eventRepository;
        this.transactionRepository = transactionRepository;
        this.stateMachine          = stateMachine;
        this.auditService          = auditService;
        this.eventMapper           = eventMapper;
        this.gatewayProperties     = gatewayProperties;
        this.objectMapper          = objectMapper;
        this.verifiers             = verifierList.stream()
                .collect(Collectors.toMap(WebhookSignatureVerifier::gateway, Function.identity()));
    }

    /**
     * Main entry point called by each gateway-specific controller endpoint.
     *
     * @param gateway        which gateway sent this event
     * @param rawBody        raw request body bytes — used for signature verification
     * @param signature      value of the gateway's signature header
     * @param rawEventType   gateway-native event type string (e.g. "payment.captured")
     * @param deduplicationKey  gateway event ID used to prevent double-processing
     */
    @Transactional
    public UUID process(GatewayName gateway,
                        byte[] rawBody,
                        String signature,
                        String rawEventType,
                        String deduplicationKey) {

        // 1. Verify signature
        verifySignature(gateway, rawBody, signature);

        // 2. Deduplicate — return existing event ID if already seen
        if (eventRepository.existsByDeduplicationKey(deduplicationKey)) {
            log.info("Duplicate webhook ignored: gateway={} dedupKey={}", gateway, deduplicationKey);
            return eventRepository.findByDeduplicationKey(deduplicationKey)
                    .map(ProcessedWebhookEvent::getId)
                    .orElse(null);
        }

        // 3. Map to canonical event type
        WebhookEventType eventType = eventMapper.mapEventType(gateway, rawEventType);
        String payload = new String(rawBody, java.nio.charset.StandardCharsets.UTF_8);

        // 4. Resolve linked transaction (best-effort — may be null for unknown events)
        Transaction transaction = resolveTransaction(gateway, payload);

        // 5. Persist the event record
        ProcessedWebhookEvent event = ProcessedWebhookEvent.builder()
                .gateway(gateway)
                .eventType(eventType)
                .deduplicationKey(deduplicationKey)
                .rawPayload(payload)
                .signature(signature)
                .transaction(transaction)
                .processed(false)
                .processingAttempts(0)
                .build();
        event = eventRepository.save(event);

        // 6. Drive state machine if this event maps to a transition
        if (transaction != null && eventType != WebhookEventType.UNKNOWN) {
            Optional<TransitionEvent> transitionEvent =
                    eventMapper.mapTransitionEvent(gateway, eventType);

            transitionEvent.ifPresent(te -> {
                try {
                    if (stateMachine.canTransition(transaction, te)) {
                        stateMachine.transition(transaction, te);
                        log.info("Webhook drove transition: txn={} event={} transition={}",
                                transaction.getId(), eventType, te);
                    } else {
                        log.info("Webhook transition skipped (not applicable): txn={} state={} event={}",
                                transaction.getId(), transaction.getInternalState(), te);
                    }
                } catch (Exception ex) {
                    log.warn("State transition failed for webhook txn={} event={}: {}",
                            transaction.getId(), te, ex.getMessage());
                }
            });

            // 7. Audit log
            Transaction reloaded = transactionRepository.findById(transaction.getId())
                    .orElse(transaction);
            auditService.record(
                    AuditEvent.builder()
                            .transaction(reloaded)
                            .action("WEBHOOK_" + eventType.name())
                            .performedBy("webhook")
                            .toStatus(reloaded.getStatus())
                            .gateway(gateway)
                            .metadata("dedupKey=" + deduplicationKey)
                            .build()
            );
        }

        // 8. Mark processed
        event.setProcessed(true);
        event.setProcessedAt(Instant.now());
        event.setProcessingAttempts(1);
        eventRepository.save(event);

        return event.getId();
    }

    // ── Signature verification ────────────────────────────────────────────────

    private void verifySignature(GatewayName gateway, byte[] rawBody, String signature) {
        WebhookSignatureVerifier verifier = verifiers.get(gateway);
        if (verifier == null) {
            log.warn("No signature verifier registered for gateway={}", gateway);
            return; // allow through for gateways without a verifier (e.g. MOCK)
        }

        String secret = resolveSecret(gateway);
        if (secret == null || secret.isBlank()) {
            log.warn("No webhook secret configured for gateway={} — skipping verification", gateway);
            return;
        }

        if (!verifier.verify(rawBody, signature, secret)) {
            throw new WebhookSignatureException(
                    "Invalid webhook signature for gateway: " + gateway.getDisplayName());
        }
    }

    private String resolveSecret(GatewayName gateway) {
        return switch (gateway) {
            case STRIPE   -> gatewayProperties.getStripe().getWebhookSecret();
            case RAZORPAY -> gatewayProperties.getRazorpay().getWebhookSecret();
            default       -> null;
        };
    }

    // ── Transaction resolution ────────────────────────────────────────────────

    /**
     * Attempts to find the transaction linked to this webhook event by inspecting
     * well-known fields in the JSON payload for each gateway.
     */
    private Transaction resolveTransaction(GatewayName gateway, String payload) {
        try {
            JsonNode root = objectMapper.readTree(payload);
            Optional<String> gatewayTxnId = extractGatewayTransactionId(gateway, root);
            if (gatewayTxnId.isPresent()) {
                Optional<Transaction> txn =
                        transactionRepository.findByGatewayTransactionId(gatewayTxnId.get());
                if (txn.isPresent()) return txn.get();
            }

            Optional<String> orderId = extractOrderId(gateway, root);
            if (orderId.isPresent()) {
                return transactionRepository.findByOrderId(orderId.get()).orElse(null);
            }
        } catch (Exception e) {
            log.warn("Could not resolve transaction from webhook payload: {}", e.getMessage());
        }
        return null;
    }

    private Optional<String> extractGatewayTransactionId(GatewayName gateway, JsonNode root) {
        return switch (gateway) {
            case STRIPE   -> optText(root.path("data").path("object").path("id"));
            case RAZORPAY -> optText(root.path("payload").path("payment").path("entity").path("id"));
            case PAYU     -> optText(root.path("mihpayid"));
            case PHONEPE  -> optText(root.path("data").path("merchantTransactionId"));
            default       -> Optional.empty();
        };
    }

    private Optional<String> extractOrderId(GatewayName gateway, JsonNode root) {
        return switch (gateway) {
            case STRIPE   -> optText(root.path("data").path("object").path("metadata").path("order_id"));
            case RAZORPAY -> optText(root.path("payload").path("payment").path("entity").path("description"));
            case PAYU     -> optText(root.path("txnid"));
            case PHONEPE  -> optText(root.path("data").path("merchantOrderId"));
            default       -> Optional.empty();
        };
    }

    private Optional<String> optText(JsonNode node) {
        return (node != null && !node.isMissingNode() && !node.isNull())
                ? Optional.of(node.asText())
                : Optional.empty();
    }
}
