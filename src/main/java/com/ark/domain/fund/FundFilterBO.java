package com.ark.domain.fund;

import com.ark.domain.common.RangeBO;
import com.ark.domain.common.Status;

import java.time.Instant;
import java.util.Set;

/** Optional list filters; null or empty means "don't filter on this". Time ranges: from inclusive, to exclusive. */
public record FundFilterBO(Set<Long> ids, Status status, RangeBO<Instant> created, RangeBO<Instant> updated) {

    public FundFilterBO {
        ids = ids == null ? Set.of() : Set.copyOf(ids);
        created = created == null ? RangeBO.unbounded() : created;
        updated = updated == null ? RangeBO.unbounded() : updated;
    }
}
