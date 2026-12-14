package com.ark.domain.report;

import java.math.BigDecimal;

/** Credits, debits and number of transactions in a period. */
public record PeriodTotalsBO(BigDecimal credits, BigDecimal debits, long transactionCount) {
}
