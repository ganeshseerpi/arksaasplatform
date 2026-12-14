package com.ark.api.investor;

import com.ark.api.common.PageResponse;
import com.ark.api.common.SortApiMapper;
import com.ark.domain.common.PageBO;
import com.ark.domain.common.PageRequestBO;
import com.ark.domain.common.RangeBO;
import com.ark.domain.common.SortBO;
import com.ark.domain.common.SortDirection;
import com.ark.domain.investor.InvestorBO;
import com.ark.domain.investor.InvestorFilterBO;
import com.ark.domain.investor.InvestorSortField;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

final class InvestorApiMapper {

    private static final Map<String, InvestorSortField> SORT_FIELDS = new LinkedHashMap<>();
    static {
        SORT_FIELDS.put("createdTime", InvestorSortField.CREATED_TIME);
        SORT_FIELDS.put("updatedTime", InvestorSortField.UPDATED_TIME);
    }
    private static final SortBO<InvestorSortField> DEFAULT_SORT = new SortBO<>(InvestorSortField.CREATED_TIME, SortDirection.DESC);

    private InvestorApiMapper() {
    }

    static InvestorResponse toResponse(InvestorBO bo) {
        return new InvestorResponse(bo.id(), bo.name(), bo.email(), bo.status(), bo.createdTime(), bo.updatedTime());
    }

    static PageResponse<InvestorResponse> toResponse(PageBO<InvestorBO> page) {
        return new PageResponse<>(page.items().stream().map(InvestorApiMapper::toResponse).toList(),
                page.page(), page.size(), page.totalItems(), page.totalPages());
    }

    static InvestorFilterBO toFilter(InvestorSearchRequest r) {
        return new InvestorFilterBO(
                r.id() == null ? Set.of() : Set.copyOf(r.id()),
                r.status(),
                RangeBO.of("created", r.createdFrom(), r.createdTo()),
                RangeBO.of("updated", r.updatedFrom(), r.updatedTo()));
    }

    static SortBO<InvestorSortField> toSort(InvestorSearchRequest r) {
        return SortApiMapper.toSort(r.sort(), SORT_FIELDS, DEFAULT_SORT);
    }

    static PageRequestBO toPage(InvestorSearchRequest r) {
        return new PageRequestBO(r.page(), r.size());
    }
}
