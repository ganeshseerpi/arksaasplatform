package com.ark.adapter.persistence.report;

import com.ark.domain.common.PageBO;
import com.ark.domain.common.PageRequestBO;
import com.ark.domain.report.FundActivityBO;
import com.ark.domain.report.FundActivityFilterBO;
import com.ark.domain.report.InvestorBalanceBO;
import com.ark.domain.report.InvestorBalanceFilterBO;
import com.ark.domain.report.MonthlyTotalsBO;
import com.ark.domain.report.PeriodTotalsBO;
import com.ark.domain.report.StatementLineBO;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Read-only aggregate queries over funds, investors and transactions, in BOs. Soft-deleted rows never
 * count. "Net" means credits minus debits. All date bounds are inclusive.
 */
public interface ReportPersistenceAdapter {

    /** One row per live fund matching the filter, ordered by fund name then id. */
    PageBO<FundActivityBO> fundActivity(FundActivityFilterBO filter, PageRequestBO page);

    /** One row per (live investor, live fund) with transactions, ordered by investor then fund name. */
    PageBO<InvestorBalanceBO> investorBalances(InvestorBalanceFilterBO filter, PageRequestBO page);

    /** Credits and debits per month with activity, oldest first. */
    List<MonthlyTotalsBO> fundMonthlyTotals(Long fundId, LocalDate from, LocalDate to);

    /**
     * Net of transactions dated before {@code before}.
     *
     * @param investorId null for all investors of the fund
     */
    BigDecimal netBefore(Long fundId, Long investorId, LocalDate before);

    /** Totals of one investor's transactions in one fund within the period. */
    PeriodTotalsBO periodTotals(Long fundId, Long investorId, LocalDate from, LocalDate to);

    /**
     * One page of an investor's transactions in a fund within the period, ordered by date then id.
     * {@code runningBalance} starts from {@code openingBalance} and covers the whole period, not just the page.
     */
    List<StatementLineBO> statementLines(Long fundId, Long investorId, LocalDate from, LocalDate to,
                                         BigDecimal openingBalance, PageRequestBO page);
}
