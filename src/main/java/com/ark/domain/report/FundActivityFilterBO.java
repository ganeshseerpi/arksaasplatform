package com.ark.domain.report;

import com.ark.domain.common.RangeBO;
import com.ark.domain.common.Status;

import java.time.LocalDate;
import java.util.Set;

/**
 * Which funds and period the fund activity report covers. {@code period} is inclusive at both ends and
 * always bounded; empty {@code fundIds} and null {@code status} mean "all".
 */
public record FundActivityFilterBO(Set<Long> fundIds, Status status, RangeBO<LocalDate> period) {

    public FundActivityFilterBO {
        fundIds = fundIds == null ? Set.of() : Set.copyOf(fundIds);
        if (period == null || period.from() == null || period.to() == null) {
            throw new IllegalArgumentException("period must have both ends");
        }
    }
}
