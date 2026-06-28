package org.com.paycore.account;

import java.math.BigDecimal;

public record AccountResponse(
        Long accountId,
        AccountType accountType,
        String currency,
        BigDecimal balance
) {}
