package com.ark.api.fund;

import com.ark.api.common.PageResponse;
import com.ark.application.fund.FundService;
import com.ark.domain.fund.FundBO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.ark.api.error.ProblemResponse;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Delete;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.PathVariable;
import io.micronaut.http.annotation.Post;
import io.micronaut.http.annotation.Put;
import io.micronaut.http.annotation.RequestBean;
import io.micronaut.http.annotation.Status;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import jakarta.validation.Valid;

import java.net.URI;

/** {@code /v1/funds}: CRUD + filtered, sorted, paginated list. Deletes are soft. */
@Tag(name = "Funds")
@Controller("/v1/funds")
@ExecuteOn(TaskExecutors.BLOCKING)
public class FundController {

    private static final String PROBLEM = "application/problem+json";

    private final FundService fundService;

    public FundController(FundService fundService) {
        this.fundService = fundService;
    }

    @Operation(operationId = "createFund", summary = "Create a fund",
            description = "Status defaults to ACTIVE. Fund names are unique among non-deleted funds.")
    @ApiResponse(responseCode = "201", description = "Created", headers = @Header(name = "Location", description = "URI of the new resource"), content = @Content(mediaType = "application/json", schema = @Schema(implementation = FundResponse.class)))
    @ApiResponse(responseCode = "400", description = "Invalid body", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(responseCode = "409", description = "A fund with this name already exists", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemResponse.class)))
    @Post
    public HttpResponse<FundResponse> create(@Body @Valid CreateFundRequest request) {
        FundBO created = fundService.create(request.name(), request.baseCurrency(), request.status());
        return HttpResponse.created(FundApiMapper.toResponse(created), URI.create("/v1/funds/" + created.id()));
    }

    @Operation(operationId = "listFunds", summary = "List funds",
            description = "Filtered, sorted, paginated. Deleted funds are never returned.")
    @ApiResponse(responseCode = "200", description = "One page of funds")
    @ApiResponse(responseCode = "400", description = "Invalid filter, sort or paging parameter", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemResponse.class)))
    @Get
    public PageResponse<FundResponse> search(@Valid @RequestBean FundSearchRequest request) {
        return FundApiMapper.toResponse(fundService.search(
                FundApiMapper.toFilter(request), FundApiMapper.toSort(request), FundApiMapper.toPage(request)));
    }

    @Operation(operationId = "getFund", summary = "Get a fund")
    @ApiResponse(responseCode = "200", description = "The fund", content = @Content(mediaType = "application/json", schema = @Schema(implementation = FundResponse.class)))
    @ApiResponse(responseCode = "404", description = "No such fund, or it was deleted", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemResponse.class)))
    @Get("/{id}")
    public FundResponse get(@Parameter(description = "Resource id") @PathVariable Long id) {
        return FundApiMapper.toResponse(fundService.get(id));
    }

    @Operation(operationId = "updateFund", summary = "Replace a fund",
            description = "Full replacement: every field is required. The base currency cannot change once the fund has transactions (including deleted ones).")
    @ApiResponse(responseCode = "200", description = "The updated fund", content = @Content(mediaType = "application/json", schema = @Schema(implementation = FundResponse.class)))
    @ApiResponse(responseCode = "400", description = "Invalid body", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(responseCode = "404", description = "No such fund, or it was deleted", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(responseCode = "409", description = "Duplicate name, or currency change on a fund with transactions", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemResponse.class)))
    @Put("/{id}")
    public FundResponse update(@Parameter(description = "Resource id") @PathVariable Long id, @Body @Valid UpdateFundRequest request) {
        return FundApiMapper.toResponse(fundService.update(id, request.name(), request.baseCurrency(), request.status()));
    }

    @Operation(operationId = "deleteFund", summary = "Delete a fund",
            description = "Soft delete: the fund returns 404 afterwards and its name can be reused. Blocked while the fund has non-deleted transactions.")
    @ApiResponse(responseCode = "204", description = "Deleted")
    @ApiResponse(responseCode = "404", description = "No such fund, or it was already deleted", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(responseCode = "409", description = "The fund still has transactions", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemResponse.class)))
    @Delete("/{id}")
    @Status(HttpStatus.NO_CONTENT)
    public void delete(@Parameter(description = "Resource id") @PathVariable Long id) {
        fundService.delete(id);
    }
}
