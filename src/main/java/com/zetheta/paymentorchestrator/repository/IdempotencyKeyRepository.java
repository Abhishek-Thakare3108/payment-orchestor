package com.zetheta.paymentorchestrator.repository;

import com.zetheta.paymentorchestrator.entity.IdempotencyKey;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface IdempotencyKeyRepository extends JpaRepository<IdempotencyKey, UUID> {

    // ── Key lookup ────────────────────────────────────────────────────────────

    Optional<IdempotencyKey> findByKeyValue(String keyValue);

    boolean existsByKeyValue(String keyValue);

    // ── Pessimistic lock — prevents concurrent duplicate processing ────────────

    /**
     * Acquires a PostgreSQL row-level lock (SELECT FOR UPDATE) on the idempotency
     * key row. Any concurrent request with the same key will block until the first
     * request completes and releases the transaction.
     */
    @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT ik FROM IdempotencyKey ik WHERE ik.keyValue = :keyValue")
    Optional<IdempotencyKey> findByKeyValueForUpdate(@Param("keyValue") String keyValue);

    // ── By transaction ────────────────────────────────────────────────────────

    Optional<IdempotencyKey> findByTransactionId(UUID transactionId);

    List<IdempotencyKey> findAllByTransactionId(UUID transactionId);

    // ── Expiry management ─────────────────────────────────────────────────────

    List<IdempotencyKey> findByExpiresAtBefore(Instant threshold);

    @Query("""
        SELECT COUNT(ik) FROM IdempotencyKey ik
        WHERE ik.expiresAt < :threshold
        """)
    long countExpiredBefore(@Param("threshold") Instant threshold);

    /**
     * Bulk-deletes expired keys in a single statement.
     * Called by the nightly purge scheduler.
     */
    @Modifying
    @Query("""
        DELETE FROM IdempotencyKey ik
        WHERE ik.expiresAt < :threshold
        """)
    int deleteExpiredBefore(@Param("threshold") Instant threshold);
}
