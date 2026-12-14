package com.ark.api.report;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.micronaut.serde.annotation.Serdeable;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/** A fund's flows per month; months without activity are included with zeros. */
@Serdeable
public record FundMonthlyFlowsResponse(
        Long fundId,
        String fundName,
        String currency,
        @Schema(description = "Net of all transactions before the first month", example = "120000.00",
                requiredMode = Schema.RequiredMode.REQUIRED) String openingCumulative,
        @JsonInclude(JsonInclude.Include.ALWAYS) List<MonthlyFlowResponse> months) {
}
