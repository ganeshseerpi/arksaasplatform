package com.ark.application.report;

import com.ark.domain.common.PageBO;
import com.ark.domain.common.PageRequestBO;
import com.ark.domain.report.FundActivityBO;
import com.ark.domain.report.FundActivityFilterBO;
import com.ark.domain.report.FundMonthlyFlowsBO;
import com.ark.domain.report.InvestorBalanceBO;
import com.ark.domain.report.InvestorBalanceFilterBO;
import com.ark.domain.report.InvestorStatementBO;

import java.time.LocalDate;
import java.time.YearMonth;

/** Read-only reports over funds, investors and their transactions. Deleted rows never count. */
public interface ReportService {

    /** Longest range {@link #fundMonthlyFlows} accepts, in months. */
    int MAX_MONTHS = 120;

    PageBO<FundActivityBO> fundActivity(FundActivityFilterBO filter, PageRequestBO page);

    PageBO<InvestorBalanceBO> investorBalances(InvestorBalanceFilterBO filter, PageRequestBO page);

    /**
     * @throws com.ark.domain.fund.FundNotFoundException if the fund is missing or deleted
     * @throws com.ark.domain.common.InvalidInputException if {@code from} is after {@code to} or the
     *         range is longer than {@link #MAX_MONTHS}
     */
    FundMonthlyFlowsBO fundMonthlyFlows(Long fundId, YearMonth from, YearMonth to);

    /**
     * @throws com.ark.domain.investor.InvestorNotFoundException if the investor is missing or deleted
     * @throws com.ark.domain.fund.FundNotFoundException if the fund is missing or deleted
     * @throws com.ark.domain.common.InvalidInputException if {@code dateFrom} is after {@code dateTo}
     */
    InvestorStatementBO investorStatement(Long investorId, Long fundId, LocalDate dateFrom, LocalDate dateTo,
                                          PageRequestBO page);
}
