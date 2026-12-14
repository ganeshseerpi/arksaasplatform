package com.ark.api.common;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Money goes out as a decimal string with the column's 2 decimals, e.g. "250000.00" or "-1500.50". */
public final class MoneyApiMapper {

    /** Matches the NUMERIC(19,2) amount column. */
    public static final int SCALE = 2;

    private MoneyApiMapper() {
    }

    public static String format(BigDecimal amount) {
        return amount.setScale(SCALE, RoundingMode.HALF_EVEN).toPlainString();
    }
}
