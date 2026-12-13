package com.ark.api.tenant;

import com.ark.api.common.PageResponse;
import com.ark.domain.common.PageBO;
import com.ark.domain.tenant.TenantBO;

final class TenantApiMapper {

    private TenantApiMapper() {
    }

    static TenantResponse toResponse(TenantBO bo) {
        return new TenantResponse(bo.id(), bo.name(), bo.createdTime(), bo.updatedTime());
    }

    static PageResponse<TenantResponse> toResponse(PageBO<TenantBO> page) {
        return new PageResponse<>(
                page.items().stream().map(TenantApiMapper::toResponse).toList(),
                page.page(),
                page.size(),
                page.totalItems(),
                page.totalPages());
    }
}
