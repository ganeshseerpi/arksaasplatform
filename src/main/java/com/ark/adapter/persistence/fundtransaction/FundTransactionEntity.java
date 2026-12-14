package com.ark.adapter.persistence.fundtransaction;

import com.ark.domain.fundtransaction.Direction;
import com.ark.domain.fundtransaction.TransactionType;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.data.annotation.DateCreated;
import io.micronaut.data.annotation.DateUpdated;
import io.micronaut.data.annotation.GeneratedValue;
import io.micronaut.data.annotation.Id;
import io.micronaut.data.annotation.MappedEntity;
import io.micronaut.data.annotation.Where;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** Row of the {@code fund_transaction} table; {@code @Where} hides soft-deleted rows from generated queries. */
@MappedEntity("fund_transaction")
@Where("@.deleted_time IS NULL")
record FundTransactionEntity(
        @Id @GeneratedValue @Nullable Long id,
        Long fundId,
        Long investorId,
        TransactionType transactionType,
        Direction direction,
        LocalDate transactionDate,
        BigDecimal amount,
        String currency,
        @DateCreated @Nullable Instant createdTime,
        @DateUpdated @Nullable Instant updatedTime) {
}
