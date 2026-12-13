package com.ark.domain.common;

/**
 * Which page of results to fetch. {@code page} is zero-based.
 */
public record PageRequestBO(int page, int size) {

    public static final int MAX_SIZE = 100;

    public PageRequestBO {
        if (page < 0) {
            throw new IllegalArgumentException("page must be >= 0");
        }
        if (size < 1 || size > MAX_SIZE) {
            throw new IllegalArgumentException("size must be between 1 and " + MAX_SIZE);
        }
    }
}
