package com.ark.api.fundtransaction;

import com.ark.api.common.PageResponse;
import com.ark.application.fundtransaction.FundTransactionService;
import com.ark.domain.fundtransaction.FundTransactionBO;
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
@Controller("/v1/fund-transactions")
@ExecuteOn(TaskExecutors.BLOCKING)
public class FundTransactionController {

    private final FundTransactionService transactionService;

    public FundTransactionController(FundTransactionService transactionService) {
        this.transactionService = transactionService;
    }

    /** 201 + Location; 400 invalid body / amount / currency; 404 fund or investor; 409 fund or investor inactive. */
    @Post
    public HttpResponse<FundTransactionResponse> create(@Body @Valid FundTransactionRequest request) {
        FundTransactionBO created = transactionService.create(FundTransactionApiMapper.toDraft(request));
        return HttpResponse.created(FundTransactionApiMapper.toResponse(created),
                URI.create("/v1/fund-transactions/" + created.id()));
    }

    /** 200 page; 400 bad filter, sort or paging. */
    @Get
    public PageResponse<FundTransactionResponse> search(@Valid @RequestBean FundTransactionSearchRequest request) {
        return FundTransactionApiMapper.toResponse(transactionService.search(FundTransactionApiMapper.toFilter(request),
                FundTransactionApiMapper.toSort(request), FundTransactionApiMapper.toPage(request)));
    }

    /** 200; 404 missing or deleted. */
    @Get("/{id}")
    public FundTransactionResponse get(@PathVariable Long id) {
        return FundTransactionApiMapper.toResponse(transactionService.get(id));
    }

    /** 200; 400; 404 transaction, fund or investor; 409 fund or investor inactive. */
    @Put("/{id}")
    public FundTransactionResponse update(@PathVariable Long id, @Body @Valid FundTransactionRequest request) {
        return FundTransactionApiMapper.toResponse(transactionService.update(id, FundTransactionApiMapper.toDraft(request)));
    }

    /** 204 (soft delete); 404 missing or already deleted. */
    @Delete("/{id}")
    @Status(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        transactionService.delete(id);
    }
}
