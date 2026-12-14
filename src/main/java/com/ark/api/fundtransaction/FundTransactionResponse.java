package com.ark.api.fundtransaction;

import com.ark.domain.fundtransaction.Direction;
import com.ark.domain.fundtransaction.TransactionType;
import io.micronaut.serde.annotation.Serdeable;

import java.time.Instant;
import java.time.LocalDate;

/** {@code amount} is a decimal string with 4 decimals, e.g. "250000.0000". */
@Serdeable
public record FundTransactionResponse(
        Long id,
        Long fundId,
        Long investorId,
        TransactionType transactionType,
        Direction direction,
        LocalDate transactionDate,
        String amount,
        String currency,
        Instant createdTime,
        Instant updatedTime) {
}
