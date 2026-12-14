package com.ark.application.report;

import com.ark.adapter.persistence.fund.FundPersistenceAdapter;
import com.ark.adapter.persistence.investor.InvestorPersistenceAdapter;
import com.ark.adapter.persistence.report.ReportPersistenceAdapter;
import com.ark.domain.common.InvalidInputException;
import com.ark.domain.common.PageBO;
import com.ark.domain.common.PageRequestBO;
import com.ark.domain.common.RangeBO;
import com.ark.domain.fund.FundBO;
import com.ark.domain.fund.FundNotFoundException;
import com.ark.domain.investor.InvestorBO;
import com.ark.domain.investor.InvestorNotFoundException;
import com.ark.domain.report.FundActivityBO;
import com.ark.domain.report.FundActivityFilterBO;
import com.ark.domain.report.FundMonthlyFlowsBO;
import com.ark.domain.report.InvestorBalanceBO;
import com.ark.domain.report.InvestorBalanceFilterBO;
import com.ark.domain.report.InvestorStatementBO;
import com.ark.domain.report.MonthlyFlowBO;
import com.ark.domain.report.MonthlyTotalsBO;
import com.ark.domain.report.PeriodTotalsBO;
import com.ark.domain.report.StatementLineBO;
import io.micronaut.transaction.TransactionDefinition;
import io.micronaut.transaction.annotation.Transactional;
import jakarta.inject.Singleton;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Reports that run several queries use REPEATABLE READ, so opening balances, totals and lines all come
 * from one snapshot even while transactions are being written.
 */
@Singleton
public class ReportServiceImpl implements ReportService {

    private final ReportPersistenceAdapter reports;
    private final FundPersistenceAdapter funds;
    private final InvestorPersistenceAdapter investors;

    public ReportServiceImpl(ReportPersistenceAdapter reports, FundPersistenceAdapter funds,
                             InvestorPersistenceAdapter investors) {
        this.reports = reports;
        this.funds = funds;
        this.investors = investors;
    }

    @Override
    @Transactional(readOnly = true, isolation = TransactionDefinition.Isolation.REPEATABLE_READ)
    public PageBO<FundActivityBO> fundActivity(FundActivityFilterBO filter, PageRequestBO page) {
        return reports.fundActivity(filter, page);
    }

    @Override
    @Transactional(readOnly = true, isolation = TransactionDefinition.Isolation.REPEATABLE_READ)
    public PageBO<InvestorBalanceBO> investorBalances(InvestorBalanceFilterBO filter, PageRequestBO page) {
        return reports.investorBalances(filter, page);
    }

    @Override
    @Transactional(readOnly = true, isolation = TransactionDefinition.Isolation.REPEATABLE_READ)
    public FundMonthlyFlowsBO fundMonthlyFlows(Long fundId, YearMonth from, YearMonth to) {
        RangeBO.of("month", from, to);
        long months = ChronoUnit.MONTHS.between(from, to) + 1;
        if (months > MAX_MONTHS) {
            throw new InvalidInputException("month range: at most " + MAX_MONTHS + " months per request");
        }
        FundBO fund = funds.findById(fundId).orElseThrow(() -> new FundNotFoundException(fundId));

        BigDecimal opening = reports.netBefore(fundId, null, from.atDay(1));
        Map<YearMonth, MonthlyTotalsBO> withActivity = reports.fundMonthlyTotals(fundId, from.atDay(1), to.atEndOfMonth())
                .stream().collect(Collectors.toMap(MonthlyTotalsBO::month, Function.identity()));

        List<MonthlyFlowBO> flows = new ArrayList<>();
        BigDecimal cumulative = opening;
        for (YearMonth month = from; !month.isAfter(to); month = month.plusMonths(1)) {
            MonthlyTotalsBO totals = withActivity.getOrDefault(month, MonthlyTotalsBO.empty(month));
            BigDecimal net = totals.credits().subtract(totals.debits());
            cumulative = cumulative.add(net);
            flows.add(new MonthlyFlowBO(month, totals.credits(), totals.debits(), net, cumulative));
        }
        return new FundMonthlyFlowsBO(fund.id(), fund.name(), fund.baseCurrency(), opening, flows);
    }

    @Override
    @Transactional(readOnly = true, isolation = TransactionDefinition.Isolation.REPEATABLE_READ)
    public InvestorStatementBO investorStatement(Long investorId, Long fundId, LocalDate dateFrom, LocalDate dateTo,
                                                 PageRequestBO page) {
        RangeBO.of("date", dateFrom, dateTo);
        InvestorBO investor = investors.findById(investorId).orElseThrow(() -> new InvestorNotFoundException(investorId));
        FundBO fund = funds.findById(fundId).orElseThrow(() -> new FundNotFoundException(fundId));

        BigDecimal opening = reports.netBefore(fundId, investorId, dateFrom);
        PeriodTotalsBO totals = reports.periodTotals(fundId, investorId, dateFrom, dateTo);
        List<StatementLineBO> lines = reports.statementLines(fundId, investorId, dateFrom, dateTo, opening, page);

        return new InvestorStatementBO(investor.id(), investor.name(), fund.id(), fund.name(), fund.baseCurrency(),
                dateFrom, dateTo, opening, totals.credits(), totals.debits(),
                new PageBO<>(lines, page.page(), page.size(), totals.transactionCount()));
    }
}
