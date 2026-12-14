package com.ark.application.investor;

import com.ark.application.fakes.InMemoryFundTransactionPersistenceAdapter;
import com.ark.application.fakes.InMemoryInvestorPersistenceAdapter;
import com.ark.domain.common.ConflictException;
import com.ark.domain.common.Status;
import com.ark.domain.fundtransaction.FundTransactionBO;
import com.ark.domain.fundtransaction.TransactionType;
import com.ark.domain.investor.DuplicateInvestorException;
import com.ark.domain.investor.InvestorBO;
import com.ark.domain.investor.InvestorNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class InvestorServiceImplTest {

    private InMemoryFundTransactionPersistenceAdapter transactions;
    private InvestorService service;

    @BeforeEach
    void setUp() {
        transactions = new InMemoryFundTransactionPersistenceAdapter();
        service = new InvestorServiceImpl(new InMemoryInvestorPersistenceAdapter(), transactions);
    }

    @Test
    void createDefaultsToActiveAndBlankEmailMeansNone() {
        InvestorBO investor = service.create(" Jane ", "  ", null);

        assertEquals("Jane", investor.name());
        assertNull(investor.email());
        assertEquals(Status.ACTIVE, investor.status());
    }

    @Test
    void emailMustBeUniqueButManyInvestorsMayHaveNone() {
        service.create("Jane", "jane@example.com", null);
        service.create("No Email 1", null, null);
        service.create("No Email 2", null, null);

        assertThrows(DuplicateInvestorException.class, () -> service.create("Other", "jane@example.com", null));
    }

    @Test
    void updateRejectsEmailOfAnotherInvestorAndCanClearEmail() {
        service.create("Jane", "jane@example.com", null);
        InvestorBO john = service.create("John", "john@example.com", null);

        assertThrows(DuplicateInvestorException.class,
                () -> service.update(john.id(), "John", "jane@example.com", Status.ACTIVE));
        assertNull(service.update(john.id(), "John", null, Status.INACTIVE).email());
    }

    @Test
    void deleteIsBlockedByLiveTransactions() {
        InvestorBO investor = service.create("Jane", null, null);
        FundTransactionBO tx = transactions.save(FundTransactionBO.newTransaction(1L, investor.id(),
                TransactionType.CONTRIBUTION, LocalDate.now(), BigDecimal.ONE, "USD"));

        assertThrows(ConflictException.class, () -> service.delete(investor.id()));

        transactions.softDelete(tx.id());
        service.delete(investor.id());
        assertThrows(InvestorNotFoundException.class, () -> service.get(investor.id()));
    }

    @Test
    void missingInvestorThrowsNotFound() {
        assertThrows(InvestorNotFoundException.class, () -> service.get(9L));
        assertThrows(InvestorNotFoundException.class, () -> service.update(9L, "x", null, Status.ACTIVE));
        assertThrows(InvestorNotFoundException.class, () -> service.delete(9L));
    }
}
