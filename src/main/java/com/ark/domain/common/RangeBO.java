package com.ark.domain.common;

/**
 * Optional lower and upper bound for a filter; either end may be null. Whether {@code to} is inclusive
 * depends on the field: exclusive for timestamps, inclusive for dates and amounts.
 */
public record RangeBO<T extends Comparable<? super T>>(T from, T to) {

    private static final RangeBO<?> UNBOUNDED = new RangeBO<>(null, null);

    /**
     * @param name used in the error message, e.g. "created"
     * @throws InvalidInputException if both ends are set and {@code from} is after {@code to}
     */
    public static <T extends Comparable<? super T>> RangeBO<T> of(String name, T from, T to) {
        if (from != null && to != null && from.compareTo(to) > 0) {
            throw new InvalidInputException(name + " range: 'from' must not be after 'to'");
        }
        return new RangeBO<>(from, to);
    }

    @SuppressWarnings("unchecked")
    public static <T extends Comparable<? super T>> RangeBO<T> unbounded() {
        return (RangeBO<T>) UNBOUNDED;
    }

    public boolean isUnbounded() {
        return from == null && to == null;
    }
}
