package com.ark.application.fakes;

import com.ark.adapter.persistence.report.ReportPersistenceAdapter;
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
import java.util.ArrayList;
import java.util.List;

/**
 * Canned answers for the report queries (the SQL itself is covered by ReportControllerTest). Tests set
 * the public fields and read back what the service asked for.
 */
public class StubReportPersistenceAdapter implements ReportPersistenceAdapter {

    public BigDecimal netBefore = BigDecimal.ZERO;
    public List<MonthlyTotalsBO> monthlyTotals = new ArrayList<>();
    public PeriodTotalsBO periodTotals = new PeriodTotalsBO(BigDecimal.ZERO, BigDecimal.ZERO, 0);
    public List<StatementLineBO> lines = new ArrayList<>();

    public BigDecimal openingPassedToLines;
    public LocalDate netBeforeDate;
    public Long netBeforeInvestorId;

    @Override
    public PageBO<FundActivityBO> fundActivity(FundActivityFilterBO filter, PageRequestBO page) {
        throw new UnsupportedOperationException("covered by ReportControllerTest");
    }

    @Override
    public PageBO<InvestorBalanceBO> investorBalances(InvestorBalanceFilterBO filter, PageRequestBO page) {
        throw new UnsupportedOperationException("covered by ReportControllerTest");
    }

    @Override
    public List<MonthlyTotalsBO> fundMonthlyTotals(Long fundId, LocalDate from, LocalDate to) {
        return monthlyTotals;
    }

    @Override
    public BigDecimal netBefore(Long fundId, Long investorId, LocalDate before) {
        netBeforeDate = before;
        netBeforeInvestorId = investorId;
        return netBefore;
    }

    @Override
    public PeriodTotalsBO periodTotals(Long fundId, Long investorId, LocalDate from, LocalDate to) {
        return periodTotals;
    }

    @Override
    public List<StatementLineBO> statementLines(Long fundId, Long investorId, LocalDate from, LocalDate to,
                                                BigDecimal openingBalance, PageRequestBO page) {
        openingPassedToLines = openingBalance;
        return lines;
    }
}
