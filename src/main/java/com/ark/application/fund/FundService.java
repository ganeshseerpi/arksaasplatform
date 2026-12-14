package com.ark.application.fund;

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

/** Fund use cases. Soft-deleted funds behave as if they don't exist. */
public interface FundService {

    /** @throws DuplicateFundException if a live fund has this name */
    FundBO create(String name, String baseCurrency, Status status);

    /** @throws FundNotFoundException if missing or deleted */
    FundBO get(Long id);

    PageBO<FundBO> search(FundFilterBO filter, SortBO<FundSortField> sort, PageRequestBO page);

    /**
     * Replaces name, base currency and status.
     *
     * @throws FundNotFoundException if missing or deleted
     * @throws DuplicateFundException if another live fund has the new name
     * @throws ConflictException if the base currency changes and the fund has any transactions
     */
    FundBO update(Long id, String name, String baseCurrency, Status status);

    /**
     * Soft-deletes the fund.
     *
     * @throws FundNotFoundException if missing or already deleted
     * @throws ConflictException if the fund has live transactions
     */
    void delete(Long id);
}
