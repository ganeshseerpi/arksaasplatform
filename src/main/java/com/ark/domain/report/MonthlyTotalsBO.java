package com.ark.domain.report;

import java.math.BigDecimal;
import java.time.YearMonth;

/** Credits and debits of one fund in one month (only months with activity come from the database). */
public record MonthlyTotalsBO(YearMonth month, BigDecimal credits, BigDecimal debits) {

    public static MonthlyTotalsBO empty(YearMonth month) {
        return new MonthlyTotalsBO(month, BigDecimal.ZERO, BigDecimal.ZERO);
    }
}
