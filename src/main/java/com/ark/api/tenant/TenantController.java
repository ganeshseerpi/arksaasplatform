package com.ark.api.tenant;

import com.ark.api.common.PageResponse;
import com.ark.application.tenant.TenantService;
import com.ark.domain.common.PageRequestBO;
import com.ark.domain.tenant.TenantBO;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Delete;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.PathVariable;
import io.micronaut.http.annotation.Post;
import io.micronaut.http.annotation.Put;
import io.micronaut.http.annotation.QueryValue;
import io.micronaut.http.annotation.Status;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import java.net.URI;

/**
 * HTTP API for tenants. Validates input, maps between request/response objects and BOs, and picks
 * status codes. Business rules live in {@link TenantService}; errors become problem+json in
 * {@code com.ark.api.error}.
 */
@Controller("/tenants")
@ExecuteOn(TaskExecutors.BLOCKING)
public class TenantController {

    private final TenantService tenantService;

    public TenantController(TenantService tenantService) {
        this.tenantService = tenantService;
    }

    /** 201 Created + Location header; 400 invalid body; 409 duplicate name. */
    @Post
    public HttpResponse<TenantResponse> create(@Body @Valid CreateTenantRequest request) {
        TenantBO created = tenantService.create(request.name());
        return HttpResponse.created(TenantApiMapper.toResponse(created), URI.create("/tenants/" + created.id()));
    }

    /** 200 with one page of tenants sorted by name; 400 bad page/size. */
    @Get
    public PageResponse<TenantResponse> search(
            @QueryValue @Nullable String name,
            @QueryValue(defaultValue = "0") @Min(0) int page,
            @QueryValue(defaultValue = "20") @Min(1) @Max(PageRequestBO.MAX_SIZE) int size) {
        return TenantApiMapper.toResponse(tenantService.search(name, new PageRequestBO(page, size)));
    }

    /** 200; 404 not found. */
    @Get("/{id}")
    public TenantResponse get(@PathVariable Long id) {
        return TenantApiMapper.toResponse(tenantService.get(id));
    }

    /** 200; 400 invalid body; 404 not found; 409 duplicate name. */
    @Put("/{id}")
    public TenantResponse update(@PathVariable Long id, @Body @Valid UpdateTenantRequest request) {
        return TenantApiMapper.toResponse(tenantService.rename(id, request.name()));
    }

    /** 204 No Content; 404 not found. */
    @Delete("/{id}")
    @Status(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        tenantService.delete(id);
    }
}
