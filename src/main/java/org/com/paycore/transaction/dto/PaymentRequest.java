package org.com.paycore.transaction.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record PaymentRequest(
        @NotNull Long merchantUserId,
        @NotNull @Positive BigDecimal amount,
        // platform commission as a fraction, e.g. 0.10 = 10%
        @NotNull @DecimalMin("0.0") @DecimalMax("1.0") BigDecimal commissionRate,
        String description
)
{}