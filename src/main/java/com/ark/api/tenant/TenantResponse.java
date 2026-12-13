package com.ark.api.tenant;

import io.micronaut.serde.annotation.Serdeable;

import java.time.Instant;

@Serdeable
public record TenantResponse(Long id, String name, Instant createdTime, Instant updatedTime) {
}
