package com.ark.api.fund;

import com.ark.domain.common.Status;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.serde.annotation.Serdeable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** {@code status} defaults to ACTIVE. */
@Serdeable
public record CreateFundRequest(
        @NotBlank @Size(max = 255) String name,
        @NotNull @Pattern(regexp = "^[A-Z]{3}$", message = "must be a 3-letter ISO 4217 code, e.g. USD") String baseCurrency,
        @Nullable Status status) {
}
