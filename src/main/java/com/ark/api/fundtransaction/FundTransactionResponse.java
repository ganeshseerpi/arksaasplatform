package com.ark.api.fundtransaction;

import com.ark.domain.fundtransaction.Direction;
import com.ark.domain.fundtransaction.TransactionType;
import io.micronaut.serde.annotation.Serdeable;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.time.LocalDate;

/** {@code amount} is a decimal string with 2 decimals, e.g. "250000.00". */
@Serdeable
public record FundTransactionResponse(
        Long id,
        Long fundId,
        Long investorId,
        TransactionType transactionType,
        @Schema(description = "Derived from transactionType", requiredMode = Schema.RequiredMode.REQUIRED) Direction direction,
        LocalDate transactionDate,
        @Schema(description = "Decimal string with 2 decimals", example = "250000.00", requiredMode = Schema.RequiredMode.REQUIRED) String amount,
        String currency,
        Instant createdTime,
        Instant updatedTime) {
}
