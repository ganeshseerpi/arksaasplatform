package com.ark.api.error;

import com.ark.domain.tenant.TenantNotFoundException;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.annotation.Produces;
import io.micronaut.http.server.exceptions.ExceptionHandler;
import jakarta.inject.Singleton;

/** TenantNotFoundException → 404 application/problem+json. */
@Produces
@Singleton
public class TenantNotFoundExceptionHandler implements ExceptionHandler<TenantNotFoundException, HttpResponse<?>> {

    private final ProblemResponses problems;

    public TenantNotFoundExceptionHandler(ProblemResponses problems) {
        this.problems = problems;
    }

    @Override
    public HttpResponse<?> handle(HttpRequest request, TenantNotFoundException exception) {
        return problems.of(request, HttpStatus.NOT_FOUND, exception.getMessage());
    }
}
