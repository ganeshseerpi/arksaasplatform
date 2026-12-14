package com.ark.application.fund;

import com.ark.application.fakes.InMemoryFundPersistenceAdapter;
import com.ark.application.fakes.InMemoryFundTransactionPersistenceAdapter;
import com.ark.domain.common.ConflictException;
import com.ark.domain.common.Status;
import com.ark.domain.fund.DuplicateFundException;
import com.ark.domain.fund.FundBO;
import com.ark.domain.fund.FundNotFoundException;
import com.ark.domain.fundtransaction.FundTransactionBO;
import com.ark.domain.fundtransaction.TransactionType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FundServiceImplTest {

    private InMemoryFundTransactionPersistenceAdapter transactions;
    private FundService service;

    @BeforeEach
    void setUp() {
        transactions = new InMemoryFundTransactionPersistenceAdapter();
        service = new FundServiceImpl(new InMemoryFundPersistenceAdapter(), transactions);
    }

    @Test
    void createDefaultsToActiveAndTrimsName() {
        FundBO fund = service.create("  Growth I ", "USD", null);

        assertEquals("Growth I", fund.name());
        assertEquals(Status.ACTIVE, fund.status());
    }

    @Test
    void createRejectsDuplicateName() {
        service.create("Growth I", "USD", null);

        assertThrows(DuplicateFundException.class, () -> service.create("Growth I", "EUR", null));
    }

    @Test
    void nameCanBeReusedAfterDelete() {
        FundBO fund = service.create("Growth I", "USD", null);
        service.delete(fund.id());

        assertEquals("Growth I", service.create("Growth I", "USD", null).name());
    }

    @Test
    void updateReplacesFields() {
        FundBO fund = service.create("Growth I", "USD", null);

        FundBO updated = service.update(fund.id(), "Growth II", "EUR", Status.INACTIVE);

        assertEquals("Growth II", updated.name());
        assertEquals("EUR", updated.baseCurrency());
        assertEquals(Status.INACTIVE, updated.status());
    }

    @Test
    void updateRejectsNameOfAnotherFund() {
        service.create("Growth I", "USD", null);
        FundBO other = service.create("Value I", "USD", null);

        assertThrows(DuplicateFundException.class, () -> service.update(other.id(), "Growth I", "USD", Status.ACTIVE));
    }

    @Test
    void currencyCantChangeOnceFundHasTransactionsEvenDeletedOnes() {
        FundBO fund = service.create("Growth I", "USD", null);
        FundTransactionBO tx = transactions.save(transaction(fund.id()));
        transactions.softDelete(tx.id());

        assertThrows(ConflictException.class, () -> service.update(fund.id(), "Growth I", "EUR", Status.ACTIVE));
        assertEquals("Growth I (renamed)",
                service.update(fund.id(), "Growth I (renamed)", "USD", Status.ACTIVE).name());
    }

    @Test
    void deleteIsBlockedByLiveTransactionsOnly() {
        FundBO fund = service.create("Growth I", "USD", null);
        FundTransactionBO tx = transactions.save(transaction(fund.id()));

        assertThrows(ConflictException.class, () -> service.delete(fund.id()));

        transactions.softDelete(tx.id());
        service.delete(fund.id());
        assertThrows(FundNotFoundException.class, () -> service.get(fund.id()));
    }

    @Test
    void missingFundThrowsNotFound() {
        assertThrows(FundNotFoundException.class, () -> service.get(9L));
        assertThrows(FundNotFoundException.class, () -> service.update(9L, "x", "USD", Status.ACTIVE));
        assertThrows(FundNotFoundException.class, () -> service.delete(9L));
    }

    private static FundTransactionBO transaction(Long fundId) {
        return FundTransactionBO.newTransaction(fundId, 1L, TransactionType.CONTRIBUTION, LocalDate.now(),
                BigDecimal.TEN, "USD");
    }
}
