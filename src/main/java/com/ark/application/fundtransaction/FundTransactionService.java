package com.ark.application.fundtransaction;

import com.ark.domain.common.ConflictException;
import com.ark.domain.common.InvalidInputException;
import com.ark.domain.common.NotFoundException;
import com.ark.domain.common.PageBO;
import com.ark.domain.common.PageRequestBO;
import com.ark.domain.common.SortBO;
import com.ark.domain.fundtransaction.FundTransactionBO;
import com.ark.domain.fundtransaction.FundTransactionFilterBO;
import com.ark.domain.fundtransaction.FundTransactionNotFoundException;
import com.ark.domain.fundtransaction.FundTransactionSortField;

/**
 * Fund transaction use cases. Create and update take a draft built with
 * {@link FundTransactionBO#newTransaction}; its id and times are ignored.
 */
public interface FundTransactionService {

    /**
     * @throws NotFoundException if the fund or investor is missing or deleted
     * @throws ConflictException if the fund or investor is INACTIVE
     * @throws InvalidInputException if the amount isn't positive or the currency isn't the fund's
     */
    FundTransactionBO create(FundTransactionBO draft);

    /** @throws FundTransactionNotFoundException if missing or deleted */
    FundTransactionBO get(Long id);

    PageBO<FundTransactionBO> search(FundTransactionFilterBO filter, SortBO<FundTransactionSortField> sort,
                                     PageRequestBO page);

    /**
     * Replaces every editable field; same checks as {@link #create}.
     *
     * @throws FundTransactionNotFoundException if missing or deleted
     */
    FundTransactionBO update(Long id, FundTransactionBO draft);

    /** Soft-deletes the transaction. @throws FundTransactionNotFoundException if missing or already deleted */
    void delete(Long id);
}
