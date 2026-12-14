package com.ark.api.fund;

import com.ark.api.common.PageResponse;
import com.ark.application.fund.FundService;
import com.ark.domain.fund.FundBO;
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
@Controller("/v1/funds")
@ExecuteOn(TaskExecutors.BLOCKING)
public class FundController {

    private final FundService fundService;

    public FundController(FundService fundService) {
        this.fundService = fundService;
    }

    /** 201 + Location; 400 invalid body; 409 duplicate name. */
    @Post
    public HttpResponse<FundResponse> create(@Body @Valid CreateFundRequest request) {
        FundBO created = fundService.create(request.name(), request.baseCurrency(), request.status());
        return HttpResponse.created(FundApiMapper.toResponse(created), URI.create("/v1/funds/" + created.id()));
    }

    /** 200 page; 400 bad filter, sort or paging. */
    @Get
    public PageResponse<FundResponse> search(@Valid @RequestBean FundSearchRequest request) {
        return FundApiMapper.toResponse(fundService.search(
                FundApiMapper.toFilter(request), FundApiMapper.toSort(request), FundApiMapper.toPage(request)));
    }

    /** 200; 404 missing or deleted. */
    @Get("/{id}")
    public FundResponse get(@PathVariable Long id) {
        return FundApiMapper.toResponse(fundService.get(id));
    }

    /** 200; 400; 404; 409 duplicate name or currency change with transactions. */
    @Put("/{id}")
    public FundResponse update(@PathVariable Long id, @Body @Valid UpdateFundRequest request) {
        return FundApiMapper.toResponse(fundService.update(id, request.name(), request.baseCurrency(), request.status()));
    }

    /** 204 (soft delete); 404; 409 fund has live transactions. */
    @Delete("/{id}")
    @Status(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        fundService.delete(id);
    }
}
