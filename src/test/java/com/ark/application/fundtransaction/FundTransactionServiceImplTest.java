package com.ark.application.fundtransaction;

import com.ark.application.fakes.InMemoryFundPersistenceAdapter;
import com.ark.application.fakes.InMemoryFundTransactionPersistenceAdapter;
import com.ark.application.fakes.InMemoryInvestorPersistenceAdapter;
import com.ark.domain.common.ConflictException;
import com.ark.domain.common.InvalidInputException;
import com.ark.domain.common.Status;
import com.ark.domain.fund.FundBO;
import com.ark.domain.fund.FundNotFoundException;
import com.ark.domain.fundtransaction.Direction;
import com.ark.domain.fundtransaction.FundTransactionBO;
import com.ark.domain.fundtransaction.FundTransactionNotFoundException;
import com.ark.domain.fundtransaction.TransactionType;
import com.ark.domain.investor.InvestorBO;
import com.ark.domain.investor.InvestorNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FundTransactionServiceImplTest {

    private InMemoryFundPersistenceAdapter funds;
    private InMemoryInvestorPersistenceAdapter investors;
    private FundTransactionService service;
    private FundBO fund;
    private InvestorBO investor;

    @BeforeEach
    void setUp() {
        funds = new InMemoryFundPersistenceAdapter();
        investors = new InMemoryInvestorPersistenceAdapter();
        service = new FundTransactionServiceImpl(new InMemoryFundTransactionPersistenceAdapter(), funds, investors);
        fund = funds.save(FundBO.newFund("Growth I", "USD", Status.ACTIVE));
        investor = investors.save(InvestorBO.newInvestor("Jane", null, Status.ACTIVE));
    }

    @ParameterizedTest
    @EnumSource(TransactionType.class)
    void directionComesFromType(TransactionType type) {
        FundTransactionBO saved = service.create(draft(type, "100", "USD"));

        Direction expected = type == TransactionType.CONTRIBUTION || type == TransactionType.INTEREST_INCOME
                ? Direction.CREDIT : Direction.DEBIT;
        assertEquals(expected, saved.direction());
    }

    @Test
    void missingOrDeletedFundOrInvestorIsNotFound() {
        assertThrows(FundNotFoundException.class, () -> service.create(draftFor(99L, investor.id())));
        assertThrows(InvestorNotFoundException.class, () -> service.create(draftFor(fund.id(), 99L)));

        funds.softDelete(fund.id());
        assertThrows(FundNotFoundException.class, () -> service.create(draftFor(fund.id(), investor.id())));
    }

    @Test
    void inactiveFundOrInvestorIsConflict() {
        funds.save(fund.withDetails(fund.name(), fund.baseCurrency(), Status.INACTIVE));
        assertThrows(ConflictException.class, () -> service.create(draft(TransactionType.CONTRIBUTION, "1", "USD")));

        funds.save(fund);
        investors.save(investor.withDetails(investor.name(), null, Status.INACTIVE));
        assertThrows(ConflictException.class, () -> service.create(draft(TransactionType.CONTRIBUTION, "1", "USD")));
    }

    @Test
    void currencyMustMatchFundAndAmountMustBePositive() {
        assertThrows(InvalidInputException.class, () -> service.create(draft(TransactionType.CONTRIBUTION, "1", "EUR")));
        assertThrows(InvalidInputException.class, () -> service.create(draft(TransactionType.CONTRIBUTION, "0", "USD")));
    }

    @Test
    void updateRecomputesDirectionAndKeepsCreatedTime() {
        FundTransactionBO created = service.create(draft(TransactionType.CONTRIBUTION, "100", "USD"));

        FundTransactionBO updated = service.update(created.id(), draft(TransactionType.MANAGEMENT_FEE, "5", "USD"));

        assertEquals(Direction.DEBIT, updated.direction());
        assertEquals(new BigDecimal("5"), updated.amount());
        assertEquals(created.createdTime(), updated.createdTime());
    }

    @Test
    void deleteThenGetIsNotFound() {
        FundTransactionBO created = service.create(draft(TransactionType.CONTRIBUTION, "100", "USD"));

        service.delete(created.id());

        assertThrows(FundTransactionNotFoundException.class, () -> service.get(created.id()));
        assertThrows(FundTransactionNotFoundException.class, () -> service.delete(created.id()));
        assertThrows(FundTransactionNotFoundException.class,
                () -> service.update(created.id(), draft(TransactionType.CONTRIBUTION, "1", "USD")));
    }

    private FundTransactionBO draft(TransactionType type, String amount, String currency) {
        return FundTransactionBO.newTransaction(fund.id(), investor.id(), type, LocalDate.of(2026, 12, 1),
                new BigDecimal(amount), currency);
    }

    private FundTransactionBO draftFor(Long fundId, Long investorId) {
        return FundTransactionBO.newTransaction(fundId, investorId, TransactionType.CONTRIBUTION,
                LocalDate.of(2026, 12, 1), BigDecimal.ONE, "USD");
    }
}
