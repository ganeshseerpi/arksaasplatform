package com.ark.api.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.micronaut.serde.annotation.Serdeable;

import java.util.List;

/**
 * One page of a list. {@code items} is always present, as {@code []} when empty (Micronaut Serde leaves
 * out empty collections unless told otherwise).
 */
@Serdeable
public record PageResponse<T>(@JsonInclude(JsonInclude.Include.ALWAYS) List<T> items, int page, int size,
                              long totalItems, int totalPages) {
}
