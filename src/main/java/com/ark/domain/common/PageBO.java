package com.ark.domain.common;

import java.util.List;
import java.util.function.Function;

/**
 * One page of results plus the information needed to page through the rest.
 */
public record PageBO<T>(List<T> items, int page, int size, long totalItems) {

    public PageBO {
        items = List.copyOf(items);
    }

    public int totalPages() {
        return (int) ((totalItems + size - 1) / size);
    }

    public <R> PageBO<R> map(Function<? super T, ? extends R> mapper) {
        return new PageBO<>(items.stream().<R>map(mapper).toList(), page, size, totalItems);
    }
}
