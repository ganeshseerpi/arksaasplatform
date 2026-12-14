package com.ark.domain.report;

import com.ark.domain.fundtransaction.Direction;
import com.ark.domain.fundtransaction.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDate;

/** One transaction on an investor statement, with the balance after it. */
public record StatementLineBO(
        Long transactionId,
        LocalDate transactionDate,
        TransactionType transactionType,
        Direction direction,
        BigDecimal amount,
        BigDecimal runningBalance) {
}
