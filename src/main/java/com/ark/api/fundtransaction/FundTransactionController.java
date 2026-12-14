package com.ark.api.fundtransaction;

import com.ark.api.common.PageResponse;
import com.ark.application.fundtransaction.FundTransactionService;
import com.ark.domain.fundtransaction.FundTransactionBO;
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

/** {@code /v1/fund-transactions}: CRUD + filtered, sorted, paginated list. Deletes are soft. */
@Tag(name = "Fund transactions")
@Controller("/v1/fund-transactions")
@ExecuteOn(TaskExecutors.BLOCKING)
public class FundTransactionController {

    private static final String PROBLEM = "application/problem+json";

    private final FundTransactionService transactionService;

    public FundTransactionController(FundTransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @Operation(operationId = "createFundTransaction", summary = "Record a fund transaction",
            description = "The server sets direction from transactionType (CONTRIBUTION, INTEREST_INCOME: CREDIT; DISTRIBUTION, GENERAL_EXPENSE, MANAGEMENT_FEE: DEBIT). The fund and investor must exist and be ACTIVE, and currency must equal the fund base currency.")
    @ApiResponse(responseCode = "201", description = "Created", headers = @Header(name = "Location", description = "URI of the new resource"), content = @Content(mediaType = "application/json", schema = @Schema(implementation = FundTransactionResponse.class)))
    @ApiResponse(responseCode = "400", description = "Invalid body, or currency differs from the fund base currency", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(responseCode = "404", description = "Fund or investor not found", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(responseCode = "409", description = "Fund or investor is INACTIVE", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemResponse.class)))
    @Post
    public HttpResponse<FundTransactionResponse> create(@Body @Valid FundTransactionRequest request) {
        FundTransactionBO created = transactionService.create(FundTransactionApiMapper.toDraft(request));
        return HttpResponse.created(FundTransactionApiMapper.toResponse(created),
                URI.create("/v1/fund-transactions/" + created.id()));
    }

    @Operation(operationId = "listFundTransactions", summary = "List fund transactions",
            description = "Filtered, sorted, paginated. Deleted transactions are never returned.")
    @ApiResponse(responseCode = "200", description = "One page of transactions")
    @ApiResponse(responseCode = "400", description = "Invalid filter, sort or paging parameter", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemResponse.class)))
    @Get
    public PageResponse<FundTransactionResponse> search(@Valid @RequestBean FundTransactionSearchRequest request) {
        return FundTransactionApiMapper.toResponse(transactionService.search(FundTransactionApiMapper.toFilter(request),
                FundTransactionApiMapper.toSort(request), FundTransactionApiMapper.toPage(request)));
    }

    @Operation(operationId = "getFundTransaction", summary = "Get a fund transaction")
    @ApiResponse(responseCode = "200", description = "The transaction", content = @Content(mediaType = "application/json", schema = @Schema(implementation = FundTransactionResponse.class)))
    @ApiResponse(responseCode = "404", description = "No such transaction, or it was deleted", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemResponse.class)))
    @Get("/{id}")
    public FundTransactionResponse get(@Parameter(description = "Resource id") @PathVariable Long id) {
        return FundTransactionApiMapper.toResponse(transactionService.get(id));
    }

    @Operation(operationId = "updateFundTransaction", summary = "Replace a fund transaction",
            description = "Full replacement, same rules as create.")
    @ApiResponse(responseCode = "200", description = "The updated transaction", content = @Content(mediaType = "application/json", schema = @Schema(implementation = FundTransactionResponse.class)))
    @ApiResponse(responseCode = "400", description = "Invalid body, or currency differs from the fund base currency", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(responseCode = "404", description = "Transaction, fund or investor not found", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(responseCode = "409", description = "Fund or investor is INACTIVE", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemResponse.class)))
    @Put("/{id}")
    public FundTransactionResponse update(@Parameter(description = "Resource id") @PathVariable Long id, @Body @Valid FundTransactionRequest request) {
        return FundTransactionApiMapper.toResponse(transactionService.update(id, FundTransactionApiMapper.toDraft(request)));
    }

    @Operation(operationId = "deleteFundTransaction", summary = "Delete a fund transaction",
            description = "Soft delete: the transaction returns 404 afterwards but stays in the database.")
    @ApiResponse(responseCode = "204", description = "Deleted")
    @ApiResponse(responseCode = "404", description = "No such transaction, or it was already deleted", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemResponse.class)))
    @Delete("/{id}")
    @Status(HttpStatus.NO_CONTENT)
    public void delete(@Parameter(description = "Resource id") @PathVariable Long id) {
        transactionService.delete(id);
    }
}
