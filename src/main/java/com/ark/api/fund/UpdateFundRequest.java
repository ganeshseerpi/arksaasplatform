package com.ark.api.fund;

import com.ark.domain.common.Status;
import io.micronaut.serde.annotation.Serdeable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Full replacement: every field is required. */
@Serdeable
public record UpdateFundRequest(
        @NotBlank @Size(max = 255) String name,
        @NotNull @Pattern(regexp = "^[A-Z]{3}$", message = "must be a 3-letter ISO 4217 code, e.g. USD") String baseCurrency,
        @NotNull Status status) {
}
