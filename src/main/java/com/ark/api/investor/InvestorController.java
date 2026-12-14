package com.ark.api.investor;

import com.ark.api.common.PageResponse;
import com.ark.application.investor.InvestorService;
import com.ark.domain.investor.InvestorBO;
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
@Controller("/v1/investors")
@ExecuteOn(TaskExecutors.BLOCKING)
public class InvestorController {

    private final InvestorService investorService;

    public InvestorController(InvestorService investorService) {
        this.investorService = investorService;
    }

    /** 201 + Location; 400 invalid body; 409 duplicate email. */
    @Post
    public HttpResponse<InvestorResponse> create(@Body @Valid CreateInvestorRequest request) {
        InvestorBO created = investorService.create(request.name(), request.email(), request.status());
        return HttpResponse.created(InvestorApiMapper.toResponse(created), URI.create("/v1/investors/" + created.id()));
    }

    /** 200 page; 400 bad filter, sort or paging. */
    @Get
    public PageResponse<InvestorResponse> search(@Valid @RequestBean InvestorSearchRequest request) {
        return InvestorApiMapper.toResponse(investorService.search(
                InvestorApiMapper.toFilter(request), InvestorApiMapper.toSort(request), InvestorApiMapper.toPage(request)));
    }

    /** 200; 404 missing or deleted. */
    @Get("/{id}")
    public InvestorResponse get(@PathVariable Long id) {
        return InvestorApiMapper.toResponse(investorService.get(id));
    }

    /** 200; 400; 404; 409 duplicate email. */
    @Put("/{id}")
    public InvestorResponse update(@PathVariable Long id, @Body @Valid UpdateInvestorRequest request) {
        return InvestorApiMapper.toResponse(investorService.update(id, request.name(), request.email(), request.status()));
    }

    /** 204 (soft delete); 404; 409 investor has live transactions. */
    @Delete("/{id}")
    @Status(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        investorService.delete(id);
    }
}
