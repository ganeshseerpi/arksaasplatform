package com.ark.application.fund;

import com.ark.adapter.persistence.fund.FundPersistenceAdapter;
import com.ark.adapter.persistence.fundtransaction.FundTransactionPersistenceAdapter;
import com.ark.domain.common.ConflictException;
import com.ark.domain.common.PageBO;
import com.ark.domain.common.PageRequestBO;
import com.ark.domain.common.SortBO;
import com.ark.domain.common.Status;
import com.ark.domain.fund.DuplicateFundException;
import com.ark.domain.fund.FundBO;
import com.ark.domain.fund.FundFilterBO;
import com.ark.domain.fund.FundNotFoundException;
import com.ark.domain.fund.FundSortField;
import io.micronaut.transaction.annotation.Transactional;
import jakarta.inject.Singleton;

@Singleton
public class FundServiceImpl implements FundService {

    private final FundPersistenceAdapter funds;
    private final FundTransactionPersistenceAdapter transactions;

    public FundServiceImpl(FundPersistenceAdapter funds, FundTransactionPersistenceAdapter transactions) {
        this.funds = funds;
        this.transactions = transactions;
    }

    @Override
    @Transactional
    public FundBO create(String name, String baseCurrency, Status status) {
        String cleanName = name.strip();
        if (funds.existsByName(cleanName)) {
            throw new DuplicateFundException(cleanName);
        }
        return funds.save(FundBO.newFund(cleanName, baseCurrency, status == null ? Status.ACTIVE : status));
    }

    @Override
    @Transactional(readOnly = true)
    public FundBO get(Long id) {
        return funds.findById(id).orElseThrow(() -> new FundNotFoundException(id));
    }

    @Override
    @Transactional(readOnly = true)
    public PageBO<FundBO> search(FundFilterBO filter, SortBO<FundSortField> sort, PageRequestBO page) {
        return funds.search(filter, sort, page);
    }

    @Override
    @Transactional
    public FundBO update(Long id, String name, String baseCurrency, Status status) {
        String cleanName = name.strip();
        FundBO existing = get(id);
        if (funds.existsByNameExcludingId(cleanName, id)) {
            throw new DuplicateFundException(cleanName);
        }
        // Deleted transactions count too: they still reference the fund's currency (DB FK enforces this).
        if (!existing.baseCurrency().equals(baseCurrency) && transactions.existsAnyByFundId(id)) {
            throw new ConflictException("Fund " + id + " has transactions; its base currency can't change");
        }
        return funds.save(existing.withDetails(cleanName, baseCurrency, status));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        get(id);
        if (transactions.existsLiveByFundId(id)) {
            throw new ConflictException("Fund " + id + " has transactions; delete them first");
        }
        funds.softDelete(id);
    }
}
