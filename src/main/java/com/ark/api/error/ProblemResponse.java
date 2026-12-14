package com.ark.api.error;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Shape of every error body ({@code application/problem+json}, RFC 7807). Documentation only: the
 * bodies are built by {@link ProblemResponses}.
 */
@Schema(name = "Problem", description = "RFC 7807 error. `detail` is a client-facing explanation.")
public record ProblemResponse(
        @Schema(example = "about:blank") String type,
        @Schema(example = "Conflict") String title,
        @Schema(example = "409") int status,
        @Schema(example = "Fund 'Growth Fund I' already exists") String detail) {
}
