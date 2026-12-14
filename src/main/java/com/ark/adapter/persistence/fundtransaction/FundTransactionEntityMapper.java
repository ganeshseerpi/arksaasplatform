package com.ark.adapter.persistence.fundtransaction;

import com.ark.domain.fundtransaction.FundTransactionBO;

final class FundTransactionEntityMapper {

    private FundTransactionEntityMapper() {
    }

    static FundTransactionBO toBO(FundTransactionEntity e) {
        return new FundTransactionBO(e.id(), e.fundId(), e.investorId(), e.transactionType(), e.direction(),
                e.transactionDate(), e.amount(), e.currency(), e.createdTime(), e.updatedTime());
    }

    static FundTransactionEntity toEntity(FundTransactionBO bo) {
        return new FundTransactionEntity(bo.id(), bo.fundId(), bo.investorId(), bo.transactionType(), bo.direction(),
                bo.transactionDate(), bo.amount(), bo.currency(), bo.createdTime(), bo.updatedTime());
    }
}
