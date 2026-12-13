package com.ark.api.tenant;

import io.micronaut.serde.annotation.Serdeable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Serdeable
public record UpdateTenantRequest(@NotBlank @Size(max = 255) String name) {
}
