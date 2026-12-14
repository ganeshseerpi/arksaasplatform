package com.ark.domain.report;

import com.ark.domain.common.PageBO;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * An investor's activity in one fund for a period. Opening, totals and closing always cover the whole
 * period; {@code lines} is one page of it, ordered by transaction date then id.
 */
public record InvestorStatementBO(
        Long investorId,
        String investorName,
        Long fundId,
        String fundName,
        String currency,
        LocalDate dateFrom,
        LocalDate dateTo,
        BigDecimal openingBalance,
        BigDecimal totalCredits,
        BigDecimal totalDebits,
        PageBO<StatementLineBO> lines) {

    public BigDecimal closingBalance() {
        return openingBalance.add(totalCredits).subtract(totalDebits);
    }
}
