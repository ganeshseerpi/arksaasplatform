package com.ark.api.fundtransaction;

import com.ark.domain.common.PageRequestBO;
import com.ark.domain.fundtransaction.Direction;
import com.ark.domain.fundtransaction.TransactionType;
import io.micronaut.core.annotation.Introspected;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.http.annotation.QueryValue;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.Explode;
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
        @Parameter(description = "Only these ids; repeat the parameter for several (?id=1&id=2)", explode = Explode.TRUE)
        @QueryValue("id") @Nullable List<Long> id,
        @Parameter(description = "Only transactions of this fund")
        @QueryValue @Nullable Long fundId,
        @Parameter(description = "Only transactions of this investor")
        @QueryValue @Nullable Long investorId,
        @Parameter(description = "Only these types; repeat the parameter for several", explode = Explode.TRUE)
        @QueryValue("transactionType") @Nullable List<TransactionType> transactionType,
        @Parameter(description = "Only CREDIT or only DEBIT transactions")
        @QueryValue @Nullable Direction direction,
        @Parameter(description = "Only this currency (ISO 4217)")
        @QueryValue @Nullable @Pattern(regexp = "^[A-Z]{3}$") String currency,
        @Parameter(description = "Amount at least this (inclusive)")
        @QueryValue @Nullable BigDecimal amountMin,
        @Parameter(description = "Amount at most this (inclusive)")
        @QueryValue @Nullable BigDecimal amountMax,
        @Parameter(description = "Transaction date on or after (inclusive), e.g. 2026-12-01")
        @QueryValue @Nullable LocalDate dateFrom,
        @Parameter(description = "Transaction date on or before (inclusive)")
        @QueryValue @Nullable LocalDate dateTo,
        @Parameter(description = "Created at or after this instant (inclusive), ISO-8601, e.g. 2026-12-01T00:00:00Z")
        @QueryValue @Nullable Instant createdFrom,
        @Parameter(description = "Created before this instant (exclusive)")
        @QueryValue @Nullable Instant createdTo,
        @Parameter(description = "Updated at or after this instant (inclusive)")
        @QueryValue @Nullable Instant updatedFrom,
        @Parameter(description = "Updated before this instant (exclusive)")
        @QueryValue @Nullable Instant updatedTo,
        @Parameter(description = "Sort field and direction: transactionDate|createdTime|updatedTime[,asc|desc]. Default createdTime,desc; ties broken by id")
        @QueryValue @Nullable String sort,
        @Parameter(description = "Zero-based page number")
        @QueryValue(defaultValue = "0") @Min(0) int page,
        @Parameter(description = "Page size, 1 to 100")
        @QueryValue(defaultValue = "20") @Min(1) @Max(PageRequestBO.MAX_SIZE) int size) {
}
