package com.ark.api.report;

import com.ark.api.common.PageResponse;
import com.ark.domain.common.PageBO;
import com.ark.domain.common.PageRequestBO;
import com.ark.domain.common.RangeBO;
import com.ark.domain.report.FundActivityBO;
import com.ark.domain.report.FundActivityFilterBO;
import com.ark.domain.report.FundMonthlyFlowsBO;
import com.ark.domain.report.InvestorBalanceBO;
import com.ark.domain.report.InvestorBalanceFilterBO;
import com.ark.domain.report.InvestorStatementBO;
import com.ark.domain.report.MonthlyFlowBO;
import com.ark.domain.report.StatementLineBO;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.function.Function;

import static com.ark.api.common.MoneyApiMapper.format;

final class ReportApiMapper {

    private ReportApiMapper() {
    }

    static FundActivityFilterBO toFilter(FundActivityRequest r) {
        return new FundActivityFilterBO(r.fundId() == null ? null : new HashSet<>(r.fundId()), r.status(),
                RangeBO.of("date", r.dateFrom(), r.dateTo()));
    }

    static InvestorBalanceFilterBO toFilter(InvestorBalancesRequest r) {
        LocalDate asOf = r.asOf() != null ? r.asOf() : LocalDate.now(ZoneOffset.UTC);
        return new InvestorBalanceFilterBO(asOf, r.investorId(), r.fundId(), r.includeZero());
    }

    static YearMonth month(String value) {
        return YearMonth.parse(value);
    }

    static PageResponse<FundActivityResponse> toFundActivity(PageBO<FundActivityBO> page) {
        return toPage(page, a -> new FundActivityResponse(a.fundId(), a.fundName(), a.currency(),
                format(a.contributions()), format(a.interestIncome()), format(a.distributions()),
                format(a.generalExpenses()), format(a.managementFees()), format(a.totalCredits()),
                format(a.totalDebits()), format(a.netFlow()), a.transactionCount()));
    }

    static PageResponse<InvestorBalanceResponse> toInvestorBalances(PageBO<InvestorBalanceBO> page) {
        return toPage(page, b -> new InvestorBalanceResponse(b.investorId(), b.investorName(), b.fundId(),
                b.fundName(), b.currency(), format(b.balance()), b.lastActivityDate()));
    }

    static FundMonthlyFlowsResponse toResponse(FundMonthlyFlowsBO flows) {
        return new FundMonthlyFlowsResponse(flows.fundId(), flows.fundName(), flows.currency(),
                format(flows.openingCumulative()), flows.months().stream().map(ReportApiMapper::toResponse).toList());
    }

    static InvestorStatementResponse toResponse(InvestorStatementBO s) {
        return new InvestorStatementResponse(s.investorId(), s.investorName(), s.fundId(), s.fundName(),
                s.currency(), s.dateFrom(), s.dateTo(), format(s.openingBalance()), format(s.totalCredits()),
                format(s.totalDebits()), format(s.closingBalance()), toPage(s.lines(), ReportApiMapper::toResponse));
    }

    private static MonthlyFlowResponse toResponse(MonthlyFlowBO m) {
        return new MonthlyFlowResponse(m.month().toString(), format(m.credits()), format(m.debits()),
                format(m.netFlow()), format(m.cumulativeNet()));
    }

    private static StatementLineResponse toResponse(StatementLineBO l) {
        return new StatementLineResponse(l.transactionId(), l.transactionDate(), l.transactionType(),
                l.direction(), format(l.amount()), format(l.runningBalance()));
    }

    private static <B, R> PageResponse<R> toPage(PageBO<B> page, Function<B, R> mapper) {
        return new PageResponse<>(page.items().stream().map(mapper).toList(),
                page.page(), page.size(), page.totalItems(), page.totalPages());
    }

    static PageRequestBO toPage(int page, int size) {
        return new PageRequestBO(page, size);
    }
}
