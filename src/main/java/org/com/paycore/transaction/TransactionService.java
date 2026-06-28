package org.com.paycore.transaction;


import org.com.paycore.common.exception.ResourceNotFoundException;
import org.com.paycore.ledger.LedgerEntry;
import org.com.paycore.ledger.LedgerEntryRepository;
import org.com.paycore.idempotency.IdempotencyRecord;
import org.com.paycore.idempotency.IdempotencyRepository;
import org.com.paycore.transaction.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * The API-facing service the controllers call. Its job is idempotency
 * orchestration around the transactional WalletService.
 *
 * Why two services? Spring's @Transactional works via a proxy. If the
 * idempotency wrapper and the transactional method lived in the same bean, an
 * internal call would bypass the proxy and the transaction wouldn't start
 * (the "self-invocation" gotcha). Keeping them in separate beans means the
 * WalletService proxy is always honoured.
 */
@Service
@RequiredArgsConstructor
public class TransactionService {

    private final WalletService walletService;
    private final TransactionRepository transactionRepository;
    private final LedgerEntryRepository ledgerEntryRepository;
    private final IdempotencyRepository idempotencyRepository;

    // ----------------------------------------------------- public operations

    public TransactionResponse topUp(Long userId, TopUpRequest req, String idemKey) {
        return runIdempotent(idemKey, () ->
                walletService.doTopUp(userId, req.amount(), req.description(), idemKey));
    }

    public TransactionResponse transfer(Long fromUserId, TransferRequest req, String idemKey) {
        return runIdempotent(idemKey, () ->
                walletService.doTransfer(fromUserId, req.toUserId(), req.amount(),
                        req.description(), idemKey));
    }

    public TransactionResponse pay(Long fromUserId, PaymentRequest req, String idemKey) {
        return runIdempotent(idemKey, () ->
                walletService.doPayment(fromUserId, req.merchantUserId(), req.amount(),
                        req.commissionRate(), req.description(), idemKey));
    }

    public TransactionResponse refund(RefundRequest req, String idemKey) {
        Transaction original = transactionRepository.findByReference(req.transactionReference())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Transaction not found: " + req.transactionReference()));
        return runIdempotent(idemKey, () ->
                walletService.doReverse(original.getId(), req.description(), idemKey));
    }

    // -------------------------------------------------------------- queries

    @Transactional(readOnly = true)
    public TransactionResponse getByReference(UUID reference) {
        Transaction tx = transactionRepository.findByReference(reference)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Transaction not found: " + reference));
        return toResponse(tx);
    }

    // --------------------------------------------------------- idempotency

    /**
     * 1. Fast path: if we've already processed this key, return the stored result.
     * 2. Otherwise run the work.
     * 3. If two identical requests race, both pass step 1, both run, but only one
     *    can insert the idempotency row (UNIQUE constraint). The loser catches
     *    the violation here and returns the winner's result. Money moves once.
     */
    private TransactionResponse runIdempotent(String idemKey, Supplier<Transaction> work) {
        if (idemKey != null && !idemKey.isBlank()) {
            var existing = idempotencyRepository.findByIdemKey(idemKey);
            if (existing.isPresent()) {
                return loadStored(existing.get());
            }
        }
        try {
            return toResponse(work.get());
        } catch (DataIntegrityViolationException raced) {
            if (idemKey == null || idemKey.isBlank()) throw raced;
            // The conflicting transaction has committed by the time we get here
            // (Postgres blocks the duplicate insert until the winner resolves).
            IdempotencyRecord rec = idempotencyRepository.findByIdemKey(idemKey)
                    .orElseThrow(() -> raced);
            return loadStored(rec);
        }
    }

    private TransactionResponse loadStored(IdempotencyRecord rec) {
        Transaction tx = transactionRepository.findById(rec.getTransactionId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Stored transaction missing: " + rec.getTransactionId()));
        return toResponse(tx);
    }

    // ----------------------------------------------------------- mapping

    private TransactionResponse toResponse(Transaction tx) {
        List<LedgerEntryResponse> entries = ledgerEntryRepository
                .findByTransactionId(tx.getId()).stream()
                .map(this::toEntry)
                .toList();

        UUID reverses = null;
        if (tx.getReversesId() != null) {
            reverses = transactionRepository.findById(tx.getReversesId())
                    .map(Transaction::getReference).orElse(null);
        }

        return new TransactionResponse(
                tx.getReference(),
                tx.getType(),
                tx.getStatus(),
                tx.getAmount(),
                tx.getDescription(),
                reverses,
                tx.getCreatedAt(),
                entries
        );
    }

    private LedgerEntryResponse toEntry(LedgerEntry e) {
        return new LedgerEntryResponse(e.getAccountId(), e.getDirection(), e.getAmount());
    }
}