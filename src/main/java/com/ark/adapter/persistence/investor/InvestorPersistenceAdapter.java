package com.ark.adapter.persistence.investor;

import com.ark.domain.common.PageBO;
import com.ark.domain.common.PageRequestBO;
import com.ark.domain.common.SortBO;
import com.ark.domain.investor.DuplicateInvestorException;
import com.ark.domain.investor.InvestorBO;
import com.ark.domain.investor.InvestorFilterBO;
import com.ark.domain.investor.InvestorSortField;

import java.util.Optional;

/** Database access for investors, in BOs. Soft-deleted investors are invisible to every method. */
public interface InvestorPersistenceAdapter {

    /**
     * Inserts the investor if it has no id, otherwise updates it.
     *
     * @throws DuplicateInvestorException if another live investor has this email
     */
    InvestorBO save(InvestorBO investor);

    Optional<InvestorBO> findById(Long id);

    boolean existsByEmail(String email);

    boolean existsByEmailExcludingId(String email, Long excludedId);

    PageBO<InvestorBO> search(InvestorFilterBO filter, SortBO<InvestorSortField> sort, PageRequestBO page);

    /** @return false if there was no live investor with this id */
    boolean softDelete(Long id);
}
