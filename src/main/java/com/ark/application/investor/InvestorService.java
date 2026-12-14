package com.ark.application.investor;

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

/** Investor use cases. Soft-deleted investors behave as if they don't exist. */
public interface InvestorService {

    /** @throws DuplicateInvestorException if a live investor has this email */
    InvestorBO create(String name, String email, Status status);

    /** @throws InvestorNotFoundException if missing or deleted */
    InvestorBO get(Long id);

    PageBO<InvestorBO> search(InvestorFilterBO filter, SortBO<InvestorSortField> sort, PageRequestBO page);

    /**
     * Replaces name, email and status.
     *
     * @throws InvestorNotFoundException if missing or deleted
     * @throws DuplicateInvestorException if another live investor has the new email
     */
    InvestorBO update(Long id, String name, String email, Status status);

    /**
     * Soft-deletes the investor.
     *
     * @throws InvestorNotFoundException if missing or already deleted
     * @throws ConflictException if the investor has live transactions
     */
    void delete(Long id);
}
