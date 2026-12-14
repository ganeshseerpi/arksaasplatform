package com.ark.api.fundtransaction;

import com.ark.domain.common.PageRequestBO;
import com.ark.domain.fundtransaction.Direction;
import com.ark.domain.fundtransaction.TransactionType;
import io.micronaut.core.annotation.Introspected;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.http.annotation.QueryValue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Query parameters of {@code GET /v1/fund-transactions}. {@code id} and {@code transactionType} are repeatable.
 * Ranges: amount and date inclusive at both ends; created/updated {@code *From} inclusive, {@code *To} exclusive.
 * {@code sort}: {@code transactionDate|createdTime|updatedTime[,asc|desc]}; default {@code createdTime,desc}.
 */
@Introspected
public record FundTransactionSearchRequest(
        @QueryValue("id") @Nullable List<Long> id,
        @QueryValue @Nullable Long fundId,
        @QueryValue @Nullable Long investorId,
        @QueryValue("transactionType") @Nullable List<TransactionType> transactionType,
        @QueryValue @Nullable Direction direction,
        @QueryValue @Nullable @Pattern(regexp = "^[A-Z]{3}$") String currency,
        @QueryValue @Nullable BigDecimal amountMin,
        @QueryValue @Nullable BigDecimal amountMax,
        @QueryValue @Nullable LocalDate dateFrom,
        @QueryValue @Nullable LocalDate dateTo,
        @QueryValue @Nullable Instant createdFrom,
        @QueryValue @Nullable Instant createdTo,
        @QueryValue @Nullable Instant updatedFrom,
        @QueryValue @Nullable Instant updatedTo,
        @QueryValue @Nullable String sort,
        @QueryValue(defaultValue = "0") @Min(0) int page,
        @QueryValue(defaultValue = "20") @Min(1) @Max(PageRequestBO.MAX_SIZE) int size) {
}
