package com.ark.adapter.persistence.tenant;

import com.ark.domain.tenant.TenantBO;

final class TenantEntityMapper {

    private TenantEntityMapper() {
    }

    static TenantBO toBO(TenantEntity entity) {
        return new TenantBO(entity.id(), entity.name(), entity.createdTime(), entity.updatedTime());
    }

    static TenantEntity toEntity(TenantBO bo) {
        return new TenantEntity(bo.id(), bo.name(), bo.createdTime(), bo.updatedTime());
    }
}
