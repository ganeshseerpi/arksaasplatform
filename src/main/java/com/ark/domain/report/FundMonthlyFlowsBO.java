package com.ark.domain.report;

import java.math.BigDecimal;
import java.util.List;

/**
 * A fund's monthly flows. {@code openingCumulative} is the net of everything before the first month;
 * {@code months} has one entry per month in the range, including months without activity.
 */
public record FundMonthlyFlowsBO(Long fundId, String fundName, String currency, BigDecimal openingCumulative,
                                 List<MonthlyFlowBO> months) {

    public FundMonthlyFlowsBO {
        months = List.copyOf(months);
    }
}
