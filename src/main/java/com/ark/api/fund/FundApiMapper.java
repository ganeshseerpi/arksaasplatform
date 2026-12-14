package com.ark.api.fund;

import com.ark.api.common.PageResponse;
import com.ark.api.common.SortApiMapper;
import com.ark.domain.common.PageBO;
import com.ark.domain.common.PageRequestBO;
import com.ark.domain.common.RangeBO;
import com.ark.domain.common.SortBO;
import com.ark.domain.common.SortDirection;
import com.ark.domain.fund.FundBO;
import com.ark.domain.fund.FundFilterBO;
import com.ark.domain.fund.FundSortField;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

final class FundApiMapper {

    private static final Map<String, FundSortField> SORT_FIELDS = new LinkedHashMap<>();
    static {
        SORT_FIELDS.put("createdTime", FundSortField.CREATED_TIME);
        SORT_FIELDS.put("updatedTime", FundSortField.UPDATED_TIME);
    }
    private static final SortBO<FundSortField> DEFAULT_SORT = new SortBO<>(FundSortField.CREATED_TIME, SortDirection.DESC);

    private FundApiMapper() {
    }

    static FundResponse toResponse(FundBO bo) {
        return new FundResponse(bo.id(), bo.name(), bo.baseCurrency(), bo.status(), bo.createdTime(), bo.updatedTime());
    }

    static PageResponse<FundResponse> toResponse(PageBO<FundBO> page) {
        return new PageResponse<>(page.items().stream().map(FundApiMapper::toResponse).toList(),
                page.page(), page.size(), page.totalItems(), page.totalPages());
    }

    static FundFilterBO toFilter(FundSearchRequest r) {
        return new FundFilterBO(
                r.id() == null ? Set.of() : Set.copyOf(r.id()),
                r.status(),
                RangeBO.of("created", r.createdFrom(), r.createdTo()),
                RangeBO.of("updated", r.updatedFrom(), r.updatedTo()));
    }

    static SortBO<FundSortField> toSort(FundSearchRequest r) {
        return SortApiMapper.toSort(r.sort(), SORT_FIELDS, DEFAULT_SORT);
    }

    static PageRequestBO toPage(FundSearchRequest r) {
        return new PageRequestBO(r.page(), r.size());
    }
}
