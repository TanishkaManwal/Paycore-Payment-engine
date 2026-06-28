package org.com.paycore.transaction.dto;
import org.com.paycore.ledger.EntryDirection;

import java.math.BigDecimal;

public record LedgerEntryResponse(
        Long accountId,
        EntryDirection direction,
        BigDecimal amount
) {}

