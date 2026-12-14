package com.ark.api.fundtransaction;

import com.ark.api.common.PageResponse;
import com.ark.api.common.SortApiMapper;
import com.ark.domain.common.PageBO;
import com.ark.domain.common.PageRequestBO;
import com.ark.domain.common.RangeBO;
import com.ark.domain.common.SortBO;
import com.ark.domain.common.SortDirection;
import com.ark.domain.fundtransaction.FundTransactionBO;
import com.ark.domain.fundtransaction.FundTransactionFilterBO;
import com.ark.domain.fundtransaction.FundTransactionSortField;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

final class FundTransactionApiMapper {

    private static final Map<String, FundTransactionSortField> SORT_FIELDS = new LinkedHashMap<>();
    static {
        SORT_FIELDS.put("transactionDate", FundTransactionSortField.TRANSACTION_DATE);
        SORT_FIELDS.put("createdTime", FundTransactionSortField.CREATED_TIME);
        SORT_FIELDS.put("updatedTime", FundTransactionSortField.UPDATED_TIME);
    }
    private static final SortBO<FundTransactionSortField> DEFAULT_SORT =
            new SortBO<>(FundTransactionSortField.CREATED_TIME, SortDirection.DESC);

    /** Matches the NUMERIC(19,4) column. */
    private static final int AMOUNT_SCALE = 4;

    private FundTransactionApiMapper() {
    }

    /** Draft for the service: id and times are filled in when saved. */
    static FundTransactionBO toDraft(FundTransactionRequest r) {
        return FundTransactionBO.newTransaction(r.fundId(), r.investorId(), r.transactionType(), r.transactionDate(),
                new BigDecimal(r.amount()), r.currency());
    }

    static FundTransactionResponse toResponse(FundTransactionBO bo) {
        return new FundTransactionResponse(bo.id(), bo.fundId(), bo.investorId(), bo.transactionType(), bo.direction(),
                bo.transactionDate(), bo.amount().setScale(AMOUNT_SCALE, RoundingMode.HALF_EVEN).toPlainString(),
                bo.currency(), bo.createdTime(), bo.updatedTime());
    }

    static PageResponse<FundTransactionResponse> toResponse(PageBO<FundTransactionBO> page) {
        return new PageResponse<>(page.items().stream().map(FundTransactionApiMapper::toResponse).toList(),
                page.page(), page.size(), page.totalItems(), page.totalPages());
    }

    static FundTransactionFilterBO toFilter(FundTransactionSearchRequest r) {
        return new FundTransactionFilterBO(
                r.id() == null ? Set.of() : Set.copyOf(r.id()),
                r.fundId(),
                r.investorId(),
                r.transactionType() == null ? Set.of() : Set.copyOf(r.transactionType()),
                r.direction(),
                r.currency(),
                RangeBO.of("amount", r.amountMin(), r.amountMax()),
                RangeBO.of("date", r.dateFrom(), r.dateTo()),
                RangeBO.of("created", r.createdFrom(), r.createdTo()),
                RangeBO.of("updated", r.updatedFrom(), r.updatedTo()));
    }

    static SortBO<FundTransactionSortField> toSort(FundTransactionSearchRequest r) {
        return SortApiMapper.toSort(r.sort(), SORT_FIELDS, DEFAULT_SORT);
    }

    static PageRequestBO toPage(FundTransactionSearchRequest r) {
        return new PageRequestBO(r.page(), r.size());
    }
}
