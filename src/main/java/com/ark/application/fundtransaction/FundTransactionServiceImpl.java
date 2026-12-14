package com.ark.application.fundtransaction;

import com.ark.adapter.persistence.fund.FundPersistenceAdapter;
import com.ark.adapter.persistence.fundtransaction.FundTransactionPersistenceAdapter;
import com.ark.adapter.persistence.investor.InvestorPersistenceAdapter;
import com.ark.domain.common.ConflictException;
import com.ark.domain.common.InvalidInputException;
import com.ark.domain.common.PageBO;
import com.ark.domain.common.PageRequestBO;
import com.ark.domain.common.SortBO;
import com.ark.domain.fund.FundBO;
import com.ark.domain.fund.FundNotFoundException;
import com.ark.domain.fundtransaction.FundTransactionBO;
import com.ark.domain.fundtransaction.FundTransactionFilterBO;
import com.ark.domain.fundtransaction.FundTransactionNotFoundException;
import com.ark.domain.fundtransaction.FundTransactionSortField;
import com.ark.domain.investor.InvestorBO;
import com.ark.domain.investor.InvestorNotFoundException;
import io.micronaut.transaction.annotation.Transactional;
import jakarta.inject.Singleton;

import java.math.BigDecimal;

@Singleton
public class FundTransactionServiceImpl implements FundTransactionService {

    private final FundTransactionPersistenceAdapter transactions;
    private final FundPersistenceAdapter funds;
    private final InvestorPersistenceAdapter investors;

    public FundTransactionServiceImpl(FundTransactionPersistenceAdapter transactions, FundPersistenceAdapter funds,
                                      InvestorPersistenceAdapter investors) {
        this.transactions = transactions;
        this.funds = funds;
        this.investors = investors;
    }

    @Override
    @Transactional
    public FundTransactionBO create(FundTransactionBO draft) {
        checkRules(draft);
        return transactions.save(FundTransactionBO.newTransaction(draft.fundId(), draft.investorId(),
                draft.transactionType(), draft.transactionDate(), draft.amount(), draft.currency()));
    }

    @Override
    @Transactional(readOnly = true)
    public FundTransactionBO get(Long id) {
        return transactions.findById(id).orElseThrow(() -> new FundTransactionNotFoundException(id));
    }

    @Override
    @Transactional(readOnly = true)
    public PageBO<FundTransactionBO> search(FundTransactionFilterBO filter, SortBO<FundTransactionSortField> sort,
                                            PageRequestBO page) {
        return transactions.search(filter, sort, page);
    }

    @Override
    @Transactional
    public FundTransactionBO update(Long id, FundTransactionBO draft) {
        FundTransactionBO existing = get(id);
        checkRules(draft);
        return transactions.save(existing.withDetails(draft));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        if (!transactions.softDelete(id)) {
            throw new FundTransactionNotFoundException(id);
        }
    }

    /** Order matters for the status code: missing (404) before inactive (409) before bad values (400). */
    private void checkRules(FundTransactionBO draft) {
        FundBO fund = funds.findById(draft.fundId()).orElseThrow(() -> new FundNotFoundException(draft.fundId()));
        InvestorBO investor = investors.findById(draft.investorId())
                .orElseThrow(() -> new InvestorNotFoundException(draft.investorId()));
        if (!fund.isActive()) {
            throw new ConflictException("Fund " + fund.id() + " is INACTIVE; it can't take transactions");
        }
        if (!investor.isActive()) {
            throw new ConflictException("Investor " + investor.id() + " is INACTIVE; it can't make transactions");
        }
        if (draft.amount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidInputException("amount must be greater than 0");
        }
        if (!fund.baseCurrency().equals(draft.currency())) {
            throw new InvalidInputException("currency " + draft.currency() + " doesn't match fund " + fund.id()
                    + "'s base currency " + fund.baseCurrency());
        }
    }
}
