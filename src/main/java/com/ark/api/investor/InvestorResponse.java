package com.ark.api.investor;

import com.ark.domain.common.Status;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.serde.annotation.Serdeable;

import java.time.Instant;

@Serdeable
public record InvestorResponse(Long id, String name, @Nullable String email, Status status, Instant createdTime, Instant updatedTime) {
}
