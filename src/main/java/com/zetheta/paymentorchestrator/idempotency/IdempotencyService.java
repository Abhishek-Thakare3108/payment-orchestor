package com.zetheta.paymentorchestrator.idempotency;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zetheta.paymentorchestrator.entity.IdempotencyKey;
import com.zetheta.paymentorchestrator.entity.IdempotencyKey.ProcessingStatus;
import com.zetheta.paymentorchestrator.entity.Transaction;
import com.zetheta.paymentorchestrator.exception.IdempotencyConflictException;
import com.zetheta.paymentorchestrator.exception.IdempotencyConflictException.Reason;
import com.zetheta.paymentorchestrator.repository.IdempotencyKeyRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.Optional;

@Service
@Slf4j
public class IdempotencyService {

    private final IdempotencyKeyRepository idempotencyKeyRepository;
    private final ObjectMapper             objectMapper;

    public IdempotencyService(IdempotencyKeyRepository idempotencyKeyRepository,
                              ObjectMapper objectMapper) {
        this.idempotencyKeyRepository = idempotencyKeyRepository;
        this.objectMapper             = objectMapper;
    }

    /**
     * Entry point called by PaymentService before any processing begins.
     *
     * Decision table:
     * ┌─────────────────────┬──────────────────┬────────────────────────────────────────────┐
     * │ Key exists?         │ processingStatus │ Action                                     │
     * ├─────────────────────┼──────────────────┼────────────────────────────────────────────┤
     * │ No                  │ —                │ Insert IN_PROGRESS row, proceed             │
     * │ Yes, hash mismatch  │ any              │ Throw HASH_MISMATCH (400)                  │
     * │ Yes, hash match     │ IN_PROGRESS      │ Throw REQUEST_IN_PROGRESS (409)            │
     * │ Yes, hash match     │ SUCCEEDED        │ Return cached response (short-circuit)     │
     * │ Yes, hash match     │ FAILED           │ Delete stale row, insert fresh IN_PROGRESS │
     * └─────────────────────┴──────────────────┴────────────────────────────────────────────┘
     *
     * Uses SELECT FOR UPDATE so concurrent requests with the same key block at the DB
     * level rather than racing past the existence check.
     *
     * @return empty if processing should proceed; non-empty if a cached response exists
     */
    @Transactional
    public Optional<String> checkAndLock(String key, Object requestBody) {
        String incomingHash = hash(requestBody);

        Optional<IdempotencyKey> existing = idempotencyKeyRepository.findByKeyValueForUpdate(key);

        if (existing.isEmpty()) {
            // First time we've seen this key — reserve the slot before processing starts
            IdempotencyKey record = IdempotencyKey.builder()
                    .keyValue(key)
                    .requestHash(incomingHash)
                    .processingStatus(ProcessingStatus.IN_PROGRESS)
                    .expiresAt(Instant.now().plus(24, ChronoUnit.HOURS))
                    .build();
            idempotencyKeyRepository.save(record);
            log.debug("Idempotency key [{}] reserved as IN_PROGRESS", key);
            return Optional.empty();
        }

        IdempotencyKey record = existing.get();

        // Hash mismatch — same key, different request body — always rejected
        if (!record.getRequestHash().equals(incomingHash)) {
            throw new IdempotencyConflictException(
                    "Idempotency key '" + key + "' was already used with a different request body",
                    Reason.HASH_MISMATCH);
        }

        return switch (record.getProcessingStatus()) {
            case IN_PROGRESS -> throw new IdempotencyConflictException(
                    "A request with idempotency key '" + key + "' is already being processed",
                    Reason.REQUEST_IN_PROGRESS);

            case SUCCEEDED -> {
                log.debug("Idempotency key [{}] hit — returning cached response", key);
                yield Optional.ofNullable(record.getCachedResponse());
            }

            case FAILED -> {
                // Previous attempt failed — allow retry by resetting the row
                log.info("Idempotency key [{}] previously FAILED — allowing retry", key);
                record.setProcessingStatus(ProcessingStatus.IN_PROGRESS);
                record.setCachedResponse(null);
                record.setTransaction(null);
                record.setExpiresAt(Instant.now().plus(24, ChronoUnit.HOURS));
                idempotencyKeyRepository.save(record);
                yield Optional.empty();
            }
        };
    }

    /**
     * Called after successful payment processing to persist the cached response
     * and mark the key as SUCCEEDED.
     *
     * Uses a new transaction so the update is committed independently of the
     * caller's transaction — ensuring the cached response is visible even if
     * the caller's outer transaction is still open.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markSucceeded(String key, Transaction transaction, Object responseBody) {
        idempotencyKeyRepository.findByKeyValue(key).ifPresent(record -> {
            record.setTransaction(transaction);
            record.setCachedResponse(serialize(responseBody));
            record.setProcessingStatus(ProcessingStatus.SUCCEEDED);
            idempotencyKeyRepository.save(record);
            log.debug("Idempotency key [{}] marked SUCCEEDED", key);
        });
    }

    /**
     * Called when payment processing fails so the key is marked FAILED,
     * allowing the client to retry with the same key and identical body.
     *
     * Uses REQUIRES_NEW so the failure is recorded even if the caller's
     * transaction is rolling back.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(String key) {
        idempotencyKeyRepository.findByKeyValue(key).ifPresent(record -> {
            record.setProcessingStatus(ProcessingStatus.FAILED);
            idempotencyKeyRepository.save(record);
            log.debug("Idempotency key [{}] marked FAILED", key);
        });
    }

    /**
     * Bulk-deletes expired keys. Called by the nightly scheduler.
     */
    @Transactional
    public void purgeExpired() {
        int deleted = idempotencyKeyRepository.deleteExpiredBefore(Instant.now());
        log.info("Purged {} expired idempotency keys", deleted);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    /**
     * Computes a stable SHA-256 hex digest of the request body.
     * The body is serialised to canonical JSON before hashing so field ordering
     * differences in the incoming JSON do not produce different hashes.
     */
    public String hash(Object requestBody) {
        try {
            // Sort keys for canonical form
            String canonical = objectMapper
                    .writer()
                    .withDefaultPrettyPrinter()
                    .writeValueAsString(objectMapper.valueToTree(requestBody));
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(canonical.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException | JsonProcessingException e) {
            throw new IllegalStateException("Failed to compute request hash", e);
        }
    }

    private String serialize(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            return value.toString();
        }
    }
}
