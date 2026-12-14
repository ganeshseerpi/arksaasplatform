package com.ark.api.investor;

import com.ark.domain.common.Status;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.serde.annotation.Serdeable;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Full replacement: {@code name} and {@code status} required; omitting {@code email} clears it. */
@Serdeable
public record UpdateInvestorRequest(
        @NotBlank @Size(max = 255) String name,
        @Nullable @Email @Size(max = 320) String email,
        @NotNull Status status) {
}
