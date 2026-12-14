package com.ark.domain.report;

import java.math.BigDecimal;

/** One fund's transaction totals for a period. Totals are 0 when the fund had no activity. */
public record FundActivityBO(
        Long fundId,
        String fundName,
        String currency,
        BigDecimal contributions,
        BigDecimal interestIncome,
        BigDecimal distributions,
        BigDecimal generalExpenses,
        BigDecimal managementFees,
        BigDecimal totalCredits,
        BigDecimal totalDebits,
        long transactionCount) {

    public BigDecimal netFlow() {
        return totalCredits.subtract(totalDebits);
    }
}
