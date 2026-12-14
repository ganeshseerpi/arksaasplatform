package com.ark.domain.investor;

import com.ark.domain.common.RangeBO;
import com.ark.domain.common.Status;

import java.time.Instant;
import java.util.Set;

/** Optional list filters; null or empty means "don't filter on this". Time ranges: from inclusive, to exclusive. */
public record InvestorFilterBO(Set<Long> ids, Status status, RangeBO<Instant> created, RangeBO<Instant> updated) {

    public InvestorFilterBO {
        ids = ids == null ? Set.of() : Set.copyOf(ids);
        created = created == null ? RangeBO.unbounded() : created;
        updated = updated == null ? RangeBO.unbounded() : updated;
    }
}
