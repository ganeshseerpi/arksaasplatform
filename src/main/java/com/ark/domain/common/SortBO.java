package com.ark.domain.common;

import java.util.Objects;

/**
 * Sort by one field. Each resource defines its own enum of sortable fields. The persistence layer
 * always adds {@code id} in the same direction as a tie-breaker so pages are stable.
 */
public record SortBO<F extends Enum<F>>(F field, SortDirection direction) {

    public SortBO {
        Objects.requireNonNull(field, "field");
        Objects.requireNonNull(direction, "direction");
    }
}
