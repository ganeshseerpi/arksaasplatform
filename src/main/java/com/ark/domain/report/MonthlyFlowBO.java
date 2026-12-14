package com.ark.domain.report;

import java.math.BigDecimal;
import java.time.YearMonth;

/** One month of a fund's flows; {@code cumulativeNet} is the net since the fund's first transaction. */
public record MonthlyFlowBO(YearMonth month, BigDecimal credits, BigDecimal debits, BigDecimal netFlow,
                            BigDecimal cumulativeNet) {
}
