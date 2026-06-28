package org.com.paycore.transaction.dto;

import org.com.paycore.transaction.TransactionStatus;
import org.com.paycore.transaction.TransactionType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record TransactionResponse(
        UUID reference,
        TransactionType type,
        TransactionStatus status,
        BigDecimal amount,
        String description,
        UUID reverses,
        Instant createdAt,
        List<LedgerEntryResponse> entries
) {}