package com.ark.api.investor;

import com.ark.api.common.PageResponse;
import com.ark.application.investor.InvestorService;
import com.ark.domain.investor.InvestorBO;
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

/** {@code /v1/investors}: CRUD + filtered, sorted, paginated list. Deletes are soft. */
@Tag(name = "Investors")
@Controller("/v1/investors")
@ExecuteOn(TaskExecutors.BLOCKING)
public class InvestorController {

    private static final String PROBLEM = "application/problem+json";

    private final InvestorService investorService;

    public InvestorController(InvestorService investorService) {
        this.investorService = investorService;
    }

    @Operation(operationId = "createInvestor", summary = "Create an investor",
            description = "Status defaults to ACTIVE. Email is optional and unique among non-deleted investors.")
    @ApiResponse(responseCode = "201", description = "Created", headers = @Header(name = "Location", description = "URI of the new resource"), content = @Content(mediaType = "application/json", schema = @Schema(implementation = InvestorResponse.class)))
    @ApiResponse(responseCode = "400", description = "Invalid body", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(responseCode = "409", description = "An investor with this email already exists", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemResponse.class)))
    @Post
    public HttpResponse<InvestorResponse> create(@Body @Valid CreateInvestorRequest request) {
        InvestorBO created = investorService.create(request.name(), request.email(), request.status());
        return HttpResponse.created(InvestorApiMapper.toResponse(created), URI.create("/v1/investors/" + created.id()));
    }

    @Operation(operationId = "listInvestors", summary = "List investors",
            description = "Filtered, sorted, paginated. Deleted investors are never returned.")
    @ApiResponse(responseCode = "200", description = "One page of investors")
    @ApiResponse(responseCode = "400", description = "Invalid filter, sort or paging parameter", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemResponse.class)))
    @Get
    public PageResponse<InvestorResponse> search(@Valid @RequestBean InvestorSearchRequest request) {
        return InvestorApiMapper.toResponse(investorService.search(
                InvestorApiMapper.toFilter(request), InvestorApiMapper.toSort(request), InvestorApiMapper.toPage(request)));
    }

    @Operation(operationId = "getInvestor", summary = "Get an investor")
    @ApiResponse(responseCode = "200", description = "The investor", content = @Content(mediaType = "application/json", schema = @Schema(implementation = InvestorResponse.class)))
    @ApiResponse(responseCode = "404", description = "No such investor, or it was deleted", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemResponse.class)))
    @Get("/{id}")
    public InvestorResponse get(@Parameter(description = "Resource id") @PathVariable Long id) {
        return InvestorApiMapper.toResponse(investorService.get(id));
    }

    @Operation(operationId = "updateInvestor", summary = "Replace an investor",
            description = "Full replacement: name and status are required; omitting email clears it.")
    @ApiResponse(responseCode = "200", description = "The updated investor", content = @Content(mediaType = "application/json", schema = @Schema(implementation = InvestorResponse.class)))
    @ApiResponse(responseCode = "400", description = "Invalid body", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(responseCode = "404", description = "No such investor, or it was deleted", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(responseCode = "409", description = "Another investor has this email", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemResponse.class)))
    @Put("/{id}")
    public InvestorResponse update(@Parameter(description = "Resource id") @PathVariable Long id, @Body @Valid UpdateInvestorRequest request) {
        return InvestorApiMapper.toResponse(investorService.update(id, request.name(), request.email(), request.status()));
    }

    @Operation(operationId = "deleteInvestor", summary = "Delete an investor",
            description = "Soft delete: the investor returns 404 afterwards and its email can be reused. Blocked while the investor has non-deleted transactions.")
    @ApiResponse(responseCode = "204", description = "Deleted")
    @ApiResponse(responseCode = "404", description = "No such investor, or it was already deleted", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(responseCode = "409", description = "The investor still has transactions", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemResponse.class)))
    @Delete("/{id}")
    @Status(HttpStatus.NO_CONTENT)
    public void delete(@Parameter(description = "Resource id") @PathVariable Long id) {
        investorService.delete(id);
    }
}
