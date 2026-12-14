package com.ark.adapter.persistence.fund;

import com.ark.domain.common.PageBO;
import com.ark.domain.common.PageRequestBO;
import com.ark.domain.common.SortBO;
import com.ark.domain.fund.DuplicateFundException;
import com.ark.domain.fund.FundBO;
import com.ark.domain.fund.FundFilterBO;
import com.ark.domain.fund.FundSortField;

import java.util.Optional;

/** Database access for funds, in BOs. Soft-deleted funds are invisible to every method. */
public interface FundPersistenceAdapter {

    /**
     * Inserts the fund if it has no id, otherwise updates it.
     *
     * @throws DuplicateFundException if another live fund has this name
     */
    FundBO save(FundBO fund);

    Optional<FundBO> findById(Long id);

    boolean existsByName(String name);

    boolean existsByNameExcludingId(String name, Long excludedId);

    PageBO<FundBO> search(FundFilterBO filter, SortBO<FundSortField> sort, PageRequestBO page);

    /** @return false if there was no live fund with this id */
    boolean softDelete(Long id);
}
