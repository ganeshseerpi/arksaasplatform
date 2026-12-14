package com.ark.adapter.persistence.investor;

import com.ark.domain.investor.InvestorBO;

final class InvestorEntityMapper {

    private InvestorEntityMapper() {
    }

    static InvestorBO toBO(InvestorEntity e) {
        return new InvestorBO(e.id(), e.name(), e.email(), e.status(), e.createdTime(), e.updatedTime());
    }

    static InvestorEntity toEntity(InvestorBO bo) {
        return new InvestorEntity(bo.id(), bo.name(), bo.email(), bo.status(), bo.createdTime(), bo.updatedTime());
    }
}
