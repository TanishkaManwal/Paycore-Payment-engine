package org.com.paycore.ledger;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, Long> {
    List<LedgerEntry> findByAccountIdOrderByIdDesc(Long accountId);
    List<LedgerEntry> findByTransactionId(Long transactionId);
}