package org.com.paycore.transaction;

import lombok.RequiredArgsConstructor;
import org.com.paycore.account.AccountService;
import org.com.paycore.account.AccountType;
import org.com.paycore.idempotency.IdempotencyRepository;
import org.com.paycore.ledger.EntryDirection;
import org.com.paycore.ledger.LedgerEntryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.com.paycore.common.exception.ResourceNotFoundException;
import org.com.paycore.common.exception.ConflictException;
import org.com.paycore.common.exception.BadRequestException;
import org.com.paycore.ledger.LedgerEntry;
import org.com.paycore.account.Account;
import org.com.paycore.idempotency.IdempotencyRecord;


import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The transactional core. Every public method here runs inside a single DB
 * transaction (@Transactional). Either the whole money movement commits, or
 * nothing does — there is no state where one side of a transfer happened and
 * the other didn't. That atomicity is the entire point of using a relational
 * DB for money.
 *
 * Each method follows the same shape:
 *   1. validate inputs
 *   2. create a PENDING transaction row
 *   3. reserve the idempotency key (fails fast on a duplicate request)
 *   4. lock the involved accounts FOR UPDATE
 *   5. post a balanced set of ledger entries (debits == credits)
 *   6. mark the transaction COMPLETED
 */
@Service
@RequiredArgsConstructor
public class WalletService {

    private final AccountService accountService;
    private final TransactionRepository transactionRepository;
    private final LedgerEntryRepository ledgerEntryRepository;
    private final IdempotencyRepository idempotencyRepository;

    /** A single instruction to move money into/out of one account. */
    private record Posting(Long accountId, EntryDirection direction, BigDecimal amount) {}

    // ------------------------------------------------------------------ TOPUP
    @Transactional
    public Transaction doTopUp(Long userId, BigDecimal amount, String description, String idemKey) {
        requirePositive(amount);
        Long walletId = accountService.getUserWalletId(userId);
        Long clearingId = accountService.getSystemAccountId(AccountType.EXTERNAL_CLEARING);

        Transaction tx = newTransaction(TransactionType.TOPUP, amount, description);
        reserveIdempotencyKey(idemKey, tx);

        // Money enters from the external rail (clearing) into the user wallet.
        post(tx, List.of(
                new Posting(clearingId, EntryDirection.DEBIT, amount),
                new Posting(walletId,   EntryDirection.CREDIT, amount)
        ));

        return complete(tx);
    }

    // --------------------------------------------------------------- TRANSFER
    @Transactional
    public Transaction doTransfer(Long fromUserId, Long toUserId, BigDecimal amount,
                                  String description, String idemKey) {
        requirePositive(amount);
        if (fromUserId.equals(toUserId)) {
            throw new BadRequestException("Cannot transfer to yourself");
        }
        Long fromId = accountService.getUserWalletId(fromUserId);
        Long toId = accountService.getUserWalletId(toUserId);

        Transaction tx = newTransaction(TransactionType.TRANSFER, amount, description);
        reserveIdempotencyKey(idemKey, tx);

        post(tx, List.of(
                new Posting(fromId, EntryDirection.DEBIT,  amount),
                new Posting(toId,   EntryDirection.CREDIT, amount)
        ));

        return complete(tx);
    }

    // ---------------------------------------------------------------- PAYMENT
    /**
     * User pays a merchant for an order. The platform skims a commission, so
     * this is a THREE-legged entry: one debit, two credits. The marketplace
     * (Zomato/Swiggy) flavour lives here.
     */
    @Transactional
    public Transaction doPayment(Long fromUserId, Long merchantUserId, BigDecimal amount,
                                 BigDecimal commissionRate, String description, String idemKey) {
        requirePositive(amount);
        if (commissionRate.signum() < 0 || commissionRate.compareTo(BigDecimal.ONE) > 0) {
            throw new BadRequestException("commissionRate must be between 0 and 1");
        }
        if (fromUserId.equals(merchantUserId)) {
            throw new BadRequestException("Payer and merchant must differ");
        }

        Long payerId = accountService.getUserWalletId(fromUserId);
        Long merchantId = accountService.getUserWalletId(merchantUserId);
        Long revenueId = accountService.getSystemAccountId(AccountType.PLATFORM_REVENUE);

        // Round commission to 2dp; merchant gets the remainder so the legs still
        // sum exactly. Never let rounding create or destroy a paisa.
        BigDecimal commission = amount.multiply(commissionRate)
                .setScale(2, java.math.RoundingMode.HALF_UP);
        BigDecimal merchantShare = amount.subtract(commission);

        Transaction tx = newTransaction(TransactionType.PAYMENT, amount, description);
        reserveIdempotencyKey(idemKey, tx);

        List<Posting> postings = new ArrayList<>();
        postings.add(new Posting(payerId,    EntryDirection.DEBIT,  amount));
        postings.add(new Posting(merchantId, EntryDirection.CREDIT, merchantShare));
        if (commission.signum() > 0) {
            postings.add(new Posting(revenueId, EntryDirection.CREDIT, commission));
        }
        post(tx, postings);

        return complete(tx);
    }

    // --------------------------------------------------------------- REVERSAL
    /**
     * Refund: undo a prior COMPLETED transaction by writing the exact opposite
     * of each of its ledger entries. We never delete the original entries — the
     * audit trail stays intact, and "what happened" is always reconstructable.
     *
     * Because the original was balanced, the mirror is automatically balanced.
     */
    @Transactional
    public Transaction doReverse(Long originalTxId, String description, String idemKey) {
        Transaction original = transactionRepository.findById(originalTxId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Transaction not found: " + originalTxId));

        if (original.getType() == TransactionType.REVERSAL) {
            throw new ConflictException("Cannot reverse a reversal");
        }
        if (original.getStatus() == TransactionStatus.REVERSED) {
            throw new ConflictException("Transaction already reversed");
        }
        if (original.getStatus() != TransactionStatus.COMPLETED) {
            throw new ConflictException("Only COMPLETED transactions can be reversed");
        }

        List<LedgerEntry> originalEntries =
                ledgerEntryRepository.findByTransactionId(original.getId());

        Transaction reversal = newTransaction(
                TransactionType.REVERSAL, original.getAmount(), description);
        reversal.setReversesId(original.getId());
        reserveIdempotencyKey(idemKey, reversal);

        // Flip every entry: a CREDIT becomes a DEBIT and vice-versa.
        List<Posting> postings = originalEntries.stream()
                .map(e -> new Posting(
                        e.getAccountId(),
                        e.getDirection() == EntryDirection.CREDIT
                                ? EntryDirection.DEBIT : EntryDirection.CREDIT,
                        e.getAmount()))
                .toList();
        post(reversal, postings);

        original.setStatus(TransactionStatus.REVERSED);
        transactionRepository.save(original);

        return complete(reversal);
    }

    // =====================================================================
    //  Internals
    // =====================================================================

    private Transaction newTransaction(TransactionType type, BigDecimal amount, String description) {
        Transaction tx = Transaction.builder()
                .type(type)
                .status(TransactionStatus.PENDING)
                .amount(amount)
                .description(description)
                .build();
        // saveAndFlush so the row gets its id now; we need it for ledger entries
        // and the idempotency record.
        return transactionRepository.saveAndFlush(tx);
    }

    private Transaction complete(Transaction tx) {
        tx.setStatus(TransactionStatus.COMPLETED);
        return transactionRepository.save(tx);
    }

    /**
     * The double-entry workhorse:
     *   - locks every involved account FOR UPDATE (consistent order, no deadlock)
     *   - asserts sum(debits) == sum(credits)  <-- the invariant that defines
     *     double-entry bookkeeping; if it ever fails we have a bug, so we refuse
     *     to persist
     *   - writes the append-only ledger entries
     *   - applies each entry to the cached account balance (debit enforces the
     *     no-overdraft rule for user wallets)
     */
    private void post(Transaction tx, List<Posting> postings) {
        BigDecimal debits = BigDecimal.ZERO;
        BigDecimal credits = BigDecimal.ZERO;
        for (Posting p : postings) {
            if (p.amount().signum() <= 0) {
                throw new BadRequestException("Ledger amounts must be positive");
            }
            if (p.direction() == EntryDirection.DEBIT) debits = debits.add(p.amount());
            else credits = credits.add(p.amount());
        }
        if (debits.compareTo(credits) != 0) {
            // Defensive: a balanced set is the caller's responsibility, but we
            // verify before touching any balance.
            throw new IllegalStateException(
                    "Unbalanced transaction: debits=" + debits + " credits=" + credits);
        }

        Map<Long, Account> locked = accountService.lockAccounts(
                postings.stream().map(Posting::accountId).toList());

        for (Posting p : postings) {
            Account account = locked.get(p.accountId());
            if (account == null) {
                throw new ResourceNotFoundException("Account not found: " + p.accountId());
            }

            if (p.direction() == EntryDirection.DEBIT) {
                account.debit(p.amount());   // enforces no-overdraft
            } else {
                account.credit(p.amount());
            }

            ledgerEntryRepository.save(LedgerEntry.builder()
                    .transactionId(tx.getId())
                    .accountId(account.getId())
                    .direction(p.direction())
                    .amount(p.amount())
                    .build());
        }
        // Locked Account instances are managed entities; their updated balances
        // flush to the DB at commit. The @Version column guards against any
        // concurrent modification slipping past the row lock.
    }

    /**
     * Reserve the idempotency key by inserting a row with a UNIQUE constraint.
     * If the key was already used, saveAndFlush throws a constraint violation,
     * this transaction rolls back, and the orchestration layer
     * (TransactionService) returns the original result instead.
     */
    private void reserveIdempotencyKey(String idemKey, Transaction tx) {
        if (idemKey == null || idemKey.isBlank()) {
            return; // idempotency is opt-in via the Idempotency-Key header
        }
        idempotencyRepository.saveAndFlush(IdempotencyRecord.builder()
                .idemKey(idemKey)
                .transactionId(tx.getId())
                .build());
    }

    private void requirePositive(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new BadRequestException("Amount must be positive");
        }
    }
}
