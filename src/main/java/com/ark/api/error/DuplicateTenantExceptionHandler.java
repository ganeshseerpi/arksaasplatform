package com.ark.api.error;

import com.ark.domain.tenant.DuplicateTenantException;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.annotation.Produces;
import io.micronaut.http.server.exceptions.ExceptionHandler;
import jakarta.inject.Singleton;

/** DuplicateTenantException → 409 application/problem+json. */
@Produces
@Singleton
public class DuplicateTenantExceptionHandler implements ExceptionHandler<DuplicateTenantException, HttpResponse<?>> {

    private final ProblemResponses problems;

    public DuplicateTenantExceptionHandler(ProblemResponses problems) {
        this.problems = problems;
    }

    @Override
    public HttpResponse<?> handle(HttpRequest request, DuplicateTenantException exception) {
        return problems.of(request, HttpStatus.CONFLICT, exception.getMessage());
    }
}
