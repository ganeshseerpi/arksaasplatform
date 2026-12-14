package com.ark.adapter.persistence.fund;

import com.ark.domain.fund.FundBO;

final class FundEntityMapper {

    private FundEntityMapper() {
    }

    static FundBO toBO(FundEntity e) {
        return new FundBO(e.id(), e.name(), e.baseCurrency(), e.status(), e.createdTime(), e.updatedTime());
    }

    static FundEntity toEntity(FundBO bo) {
        return new FundEntity(bo.id(), bo.name(), bo.baseCurrency(), bo.status(), bo.createdTime(), bo.updatedTime());
    }
}
