package com.ark.api.fund;

import com.ark.domain.common.Status;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.serde.annotation.Serdeable;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** {@code status} defaults to ACTIVE. */
@Serdeable
public record CreateFundRequest(
        @Schema(example = "Growth Fund I", requiredMode = Schema.RequiredMode.REQUIRED) @NotBlank @Size(max = 255) String name,
        @Schema(description = "ISO 4217 code", example = "USD", requiredMode = Schema.RequiredMode.REQUIRED) @NotNull @Pattern(regexp = "^[A-Z]{3}$", message = "must be a 3-letter ISO 4217 code, e.g. USD") String baseCurrency,
        @Nullable Status status) {
}
