package com.ark.domain.fundtransaction;

import com.ark.domain.common.RangeBO;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;

/**
 * Optional list filters; null or empty means "don't filter on this".
 * Ranges: amount and date inclusive at both ends; created/updated from inclusive, to exclusive.
 */
public record FundTransactionFilterBO(
        Set<Long> ids,
        Long fundId,
        Long investorId,
        Set<TransactionType> types,
        Direction direction,
        String currency,
        RangeBO<BigDecimal> amount,
        RangeBO<LocalDate> transactionDate,
        RangeBO<Instant> created,
        RangeBO<Instant> updated) {

    public FundTransactionFilterBO {
        ids = ids == null ? Set.of() : Set.copyOf(ids);
        types = types == null ? Set.of() : Set.copyOf(types);
        amount = amount == null ? RangeBO.unbounded() : amount;
        transactionDate = transactionDate == null ? RangeBO.unbounded() : transactionDate;
        created = created == null ? RangeBO.unbounded() : created;
        updated = updated == null ? RangeBO.unbounded() : updated;
    }
}
