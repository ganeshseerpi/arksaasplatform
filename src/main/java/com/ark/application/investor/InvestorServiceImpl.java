package com.ark.application.investor;

import com.ark.adapter.persistence.fundtransaction.FundTransactionPersistenceAdapter;
import com.ark.adapter.persistence.investor.InvestorPersistenceAdapter;
import com.ark.domain.common.ConflictException;
import com.ark.domain.common.PageBO;
import com.ark.domain.common.PageRequestBO;
import com.ark.domain.common.SortBO;
import com.ark.domain.common.Status;
import com.ark.domain.investor.DuplicateInvestorException;
import com.ark.domain.investor.InvestorBO;
import com.ark.domain.investor.InvestorFilterBO;
import com.ark.domain.investor.InvestorNotFoundException;
import com.ark.domain.investor.InvestorSortField;
import io.micronaut.transaction.annotation.Transactional;
import jakarta.inject.Singleton;

@Singleton
public class InvestorServiceImpl implements InvestorService {

    private final InvestorPersistenceAdapter investors;
    private final FundTransactionPersistenceAdapter transactions;

    public InvestorServiceImpl(InvestorPersistenceAdapter investors, FundTransactionPersistenceAdapter transactions) {
        this.investors = investors;
        this.transactions = transactions;
    }

    @Override
    @Transactional
    public InvestorBO create(String name, String email, Status status) {
        String cleanEmail = clean(email);
        if (cleanEmail != null && investors.existsByEmail(cleanEmail)) {
            throw new DuplicateInvestorException(cleanEmail);
        }
        return investors.save(InvestorBO.newInvestor(name.strip(), cleanEmail, status == null ? Status.ACTIVE : status));
    }

    @Override
    @Transactional(readOnly = true)
    public InvestorBO get(Long id) {
        return investors.findById(id).orElseThrow(() -> new InvestorNotFoundException(id));
    }

    @Override
    @Transactional(readOnly = true)
    public PageBO<InvestorBO> search(InvestorFilterBO filter, SortBO<InvestorSortField> sort, PageRequestBO page) {
        return investors.search(filter, sort, page);
    }

    @Override
    @Transactional
    public InvestorBO update(Long id, String name, String email, Status status) {
        String cleanEmail = clean(email);
        InvestorBO existing = get(id);
        if (cleanEmail != null && investors.existsByEmailExcludingId(cleanEmail, id)) {
            throw new DuplicateInvestorException(cleanEmail);
        }
        return investors.save(existing.withDetails(name.strip(), cleanEmail, status));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        get(id);
        if (transactions.existsLiveByInvestorId(id)) {
            throw new ConflictException("Investor " + id + " has transactions; delete them first");
        }
        investors.softDelete(id);
    }

    /** Blank email means "no email". */
    private static String clean(String email) {
        return email == null || email.isBlank() ? null : email.strip();
    }
}
