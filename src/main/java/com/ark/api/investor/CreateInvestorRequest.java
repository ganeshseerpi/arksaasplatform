package com.ark.api.investor;

import com.ark.domain.common.Status;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.serde.annotation.Serdeable;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** {@code email} optional; {@code status} defaults to ACTIVE. */
@Serdeable
public record CreateInvestorRequest(
        @NotBlank @Size(max = 255) String name,
        @Nullable @Email @Size(max = 320) String email,
        @Nullable Status status) {
}
