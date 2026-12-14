package com.ark.application.report;

import com.ark.application.fakes.InMemoryFundPersistenceAdapter;
import com.ark.application.fakes.InMemoryInvestorPersistenceAdapter;
import com.ark.application.fakes.StubReportPersistenceAdapter;
import com.ark.domain.common.InvalidInputException;
import com.ark.domain.common.PageRequestBO;
import com.ark.domain.common.Status;
import com.ark.domain.fund.FundBO;
import com.ark.domain.fund.FundNotFoundException;
import com.ark.domain.fundtransaction.Direction;
import com.ark.domain.fundtransaction.TransactionType;
import com.ark.domain.investor.InvestorBO;
import com.ark.domain.investor.InvestorNotFoundException;
import com.ark.domain.report.FundMonthlyFlowsBO;
import com.ark.domain.report.InvestorStatementBO;
import com.ark.domain.report.MonthlyFlowBO;
import com.ark.domain.report.MonthlyTotalsBO;
import com.ark.domain.report.PeriodTotalsBO;
import com.ark.domain.report.StatementLineBO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ReportServiceImplTest {

    private static final PageRequestBO FIRST_PAGE = new PageRequestBO(0, 20);

    private StubReportPersistenceAdapter reports;
    private ReportServiceImpl service;
    private Long fundId;
    private Long investorId;

    @BeforeEach
    void setUp() {
        reports = new StubReportPersistenceAdapter();
        InMemoryFundPersistenceAdapter funds = new InMemoryFundPersistenceAdapter();
        InMemoryInvestorPersistenceAdapter investors = new InMemoryInvestorPersistenceAdapter();
        service = new ReportServiceImpl(reports, funds, investors);
        fundId = funds.save(FundBO.newFund("Growth I", "USD", Status.ACTIVE)).id();
        investorId = investors.save(InvestorBO.newInvestor("Jane", null, Status.INACTIVE)).id();
    }

    @Test
    void monthlyFlowsFillEmptyMonthsAndCarryTheOpeningIntoTheCumulative() {
        reports.netBefore = new BigDecimal("100");
        reports.monthlyTotals = List.of(
                new MonthlyTotalsBO(YearMonth.of(2026, 1), new BigDecimal("50"), new BigDecimal("10")),
                new MonthlyTotalsBO(YearMonth.of(2026, 3), BigDecimal.ZERO, new BigDecimal("30")));

        FundMonthlyFlowsBO flows = service.fundMonthlyFlows(fundId, YearMonth.of(2026, 1), YearMonth.of(2026, 4));

        assertEquals(LocalDate.of(2026, 1, 1), reports.netBeforeDate);
        assertNull(reports.netBeforeInvestorId, "fund-wide, not per investor");
        assertEquals("USD", flows.currency());
        assertEquals(new BigDecimal("100"), flows.openingCumulative());
        assertEquals(List.of(
                flow(2026, 1, "50", "10", "40", "140"),
                flow(2026, 2, "0", "0", "0", "140"),
                flow(2026, 3, "0", "30", "-30", "110"),
                flow(2026, 4, "0", "0", "0", "110")), flows.months());
    }

    @Test
    void monthlyFlowsRejectBadRangesAndUnknownFunds() {
        assertThrows(InvalidInputException.class,
                () -> service.fundMonthlyFlows(fundId, YearMonth.of(2026, 5), YearMonth.of(2026, 4)));
        assertEquals(120, service.fundMonthlyFlows(fundId, YearMonth.of(2017, 1), YearMonth.of(2026, 12)).months().size());
        assertThrows(InvalidInputException.class,
                () -> service.fundMonthlyFlows(fundId, YearMonth.of(2016, 12), YearMonth.of(2026, 12)));
        assertThrows(FundNotFoundException.class,
                () -> service.fundMonthlyFlows(999L, YearMonth.of(2026, 1), YearMonth.of(2026, 1)));
    }

    @Test
    void statementComputesClosingAndPagesByTheWholePeriodCount() {
        reports.netBefore = new BigDecimal("500");
        reports.periodTotals = new PeriodTotalsBO(new BigDecimal("250"), new BigDecimal("50.50"), 3);
        StatementLineBO line = new StatementLineBO(1L, LocalDate.of(2026, 12, 2), TransactionType.CONTRIBUTION,
                Direction.CREDIT, new BigDecimal("250"), new BigDecimal("750"));
        reports.lines = List.of(line);

        InvestorStatementBO statement = service.investorStatement(investorId, fundId,
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31), new PageRequestBO(0, 1));

        assertEquals(LocalDate.of(2026, 12, 1), reports.netBeforeDate);
        assertEquals(investorId, reports.netBeforeInvestorId);
        assertEquals(new BigDecimal("500"), reports.openingPassedToLines);
        assertEquals(new BigDecimal("699.50"), statement.closingBalance());
        assertEquals("Jane", statement.investorName());
        assertEquals("USD", statement.currency());
        assertEquals(List.of(line), statement.lines().items());
        assertEquals(3, statement.lines().totalItems());
        assertEquals(3, statement.lines().totalPages());
    }

    @Test
    void statementNeedsAnExistingInvestorAndFundAndAValidPeriod() {
        LocalDate from = LocalDate.of(2026, 12, 1);
        LocalDate to = LocalDate.of(2026, 12, 31);

        assertThrows(InvestorNotFoundException.class, () -> service.investorStatement(999L, fundId, from, to, FIRST_PAGE));
        assertThrows(FundNotFoundException.class, () -> service.investorStatement(investorId, 999L, from, to, FIRST_PAGE));
        assertThrows(InvalidInputException.class, () -> service.investorStatement(investorId, fundId, to, from, FIRST_PAGE));
    }

    private static MonthlyFlowBO flow(int year, int month, String credits, String debits, String net, String cumulative) {
        return new MonthlyFlowBO(YearMonth.of(year, month), new BigDecimal(credits), new BigDecimal(debits),
                new BigDecimal(net), new BigDecimal(cumulative));
    }
}
