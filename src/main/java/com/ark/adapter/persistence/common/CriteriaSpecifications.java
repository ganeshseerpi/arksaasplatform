package com.ark.adapter.persistence.common;

import com.ark.domain.common.PageBO;
import com.ark.domain.common.PageRequestBO;
import com.ark.domain.common.RangeBO;
import com.ark.domain.common.SortDirection;
import io.micronaut.data.model.Page;
import io.micronaut.data.model.Pageable;
import io.micronaut.data.model.Sort;
import io.micronaut.data.repository.jpa.criteria.PredicateSpecification;
import jakarta.persistence.criteria.Predicate;

import java.util.Collection;
import java.util.function.Function;

/**
 * Building blocks for multi-filter search with Micronaut Data criteria. Each method returns a
 * specification that adds no condition when its filter is unset, so callers can chain them with
 * {@code and(...)} regardless of which filters the request used.
 * Soft-deleted rows are excluded by the entities' {@code @Where} clause, not here.
 */
public final class CriteriaSpecifications {

    private CriteriaSpecifications() {
    }

    /** Matches every row; start of a chain. */
    public static <E> PredicateSpecification<E> all() {
        return (root, cb) -> null;
    }

    /** {@code property = value}, or no condition if value is null. */
    public static <E, T> PredicateSpecification<E> equalTo(String property, T value) {
        return value == null ? all() : (root, cb) -> cb.equal(root.get(property), value);
    }

    /** {@code property IN (values)}, or no condition if values is null or empty. */
    public static <E, T> PredicateSpecification<E> in(String property, Collection<T> values) {
        return values == null || values.isEmpty() ? all() : (root, cb) -> root.get(property).in(values);
    }

    /**
     * {@code property >= from} and {@code property < to} (or {@code <= to} when {@code toInclusive}).
     * Either end may be absent.
     */
    public static <E, T extends Comparable<? super T>> PredicateSpecification<E> inRange(
            String property, RangeBO<T> range, boolean toInclusive) {
        if (range == null || range.isUnbounded()) {
            return all();
        }
        return (root, cb) -> {
            Predicate lower = range.from() == null ? null : cb.greaterThanOrEqualTo(root.<T>get(property), range.from());
            Predicate upper = range.to() == null ? null : toInclusive
                    ? cb.lessThanOrEqualTo(root.<T>get(property), range.to())
                    : cb.lessThan(root.<T>get(property), range.to());
            if (lower == null) {
                return upper;
            }
            return upper == null ? lower : cb.and(lower, upper);
        };
    }

    /** Page request sorted by {@code sortProperty}, with {@code id} in the same direction as a tie-breaker. */
    public static Pageable pageable(PageRequestBO page, String sortProperty, SortDirection direction) {
        Sort sort = direction == SortDirection.DESC
                ? Sort.of(Sort.Order.desc(sortProperty), Sort.Order.desc("id"))
                : Sort.of(Sort.Order.asc(sortProperty), Sort.Order.asc("id"));
        return Pageable.from(page.page(), page.size(), sort);
    }

    public static <E, B> PageBO<B> toPageBO(Page<E> page, PageRequestBO request, Function<E, B> mapper) {
        return new PageBO<>(page.getContent().stream().map(mapper).toList(),
                request.page(), request.size(), page.getTotalSize());
    }
}
