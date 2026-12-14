package com.ark.api.fund;

import com.ark.domain.common.Status;
import io.micronaut.serde.annotation.Serdeable;

import java.time.Instant;

@Serdeable
public record FundResponse(Long id, String name, String baseCurrency, Status status, Instant createdTime, Instant updatedTime) {
}
