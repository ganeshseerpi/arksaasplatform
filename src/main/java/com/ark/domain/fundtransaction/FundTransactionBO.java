package com.ark.domain.fundtransaction;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * An investor's transaction applied to a fund. {@code amount} is always positive; {@code direction}
 * is derived from {@code transactionType}. {@code currency} must equal the fund's base currency.
 * {@code id} and the times are null until saved.
 */
public record FundTransactionBO(
        Long id,
        Long fundId,
        Long investorId,
        TransactionType transactionType,
        Direction direction,
        LocalDate transactionDate,
        BigDecimal amount,
        String currency,
        Instant createdTime,
        Instant updatedTime) {

    public FundTransactionBO {
        if (transactionType != null && direction != transactionType.direction()) {
            throw new IllegalArgumentException(transactionType + " must have direction " + transactionType.direction());
        }
    }

    public static FundTransactionBO newTransaction(Long fundId, Long investorId, TransactionType type,
                                                   LocalDate transactionDate, BigDecimal amount, String currency) {
        return new FundTransactionBO(null, fundId, investorId, type, type.direction(), transactionDate, amount, currency,
                null, null);
    }

    /** Copy with the editable fields replaced; keeps id and times. */
    public FundTransactionBO withDetails(FundTransactionBO details) {
        return new FundTransactionBO(id, details.fundId(), details.investorId(), details.transactionType(),
                details.transactionType().direction(), details.transactionDate(), details.amount(), details.currency(),
                createdTime, updatedTime);
    }
}
