package com.ark.api.common;

import io.micronaut.serde.annotation.Serdeable;

import java.util.List;

@Serdeable
public record PageResponse<T>(List<T> items, int page, int size, long totalItems, int totalPages) {
}
