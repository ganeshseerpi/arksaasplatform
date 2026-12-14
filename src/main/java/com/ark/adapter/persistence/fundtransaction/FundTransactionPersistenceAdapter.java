package com.ark.adapter.persistence.fundtransaction;

import com.ark.domain.common.PageBO;
import com.ark.domain.common.PageRequestBO;
import com.ark.domain.common.SortBO;
import com.ark.domain.fundtransaction.FundTransactionBO;
import com.ark.domain.fundtransaction.FundTransactionFilterBO;
import com.ark.domain.fundtransaction.FundTransactionSortField;

import java.util.Optional;

/** Database access for fund transactions, in BOs. Soft-deleted transactions are invisible unless a method says otherwise. */
public interface FundTransactionPersistenceAdapter {

    /** Inserts the transaction if it has no id, otherwise updates it. */
    FundTransactionBO save(FundTransactionBO transaction);

    Optional<FundTransactionBO> findById(Long id);

    /** True if the fund has at least one live transaction. */
    boolean existsLiveByFundId(Long fundId);

    /** True if the fund has any transaction, including soft-deleted ones. */
    boolean existsAnyByFundId(Long fundId);

    /** True if the investor has at least one live transaction. */
    boolean existsLiveByInvestorId(Long investorId);

    PageBO<FundTransactionBO> search(FundTransactionFilterBO filter, SortBO<FundTransactionSortField> sort,
                                     PageRequestBO page);

    /** @return false if there was no live transaction with this id */
    boolean softDelete(Long id);
}
