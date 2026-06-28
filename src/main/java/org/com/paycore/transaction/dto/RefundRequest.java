package org.com.paycore.transaction.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record RefundRequest(
        @NotNull UUID transactionReference,
        String description
) {}
