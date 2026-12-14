package com.ark.api.error;

import com.ark.domain.common.NotFoundException;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.annotation.Produces;
import io.micronaut.http.server.exceptions.ExceptionHandler;
import jakarta.inject.Singleton;

/** NotFoundException and its subclasses → 404 application/problem+json. */
@Produces
@Singleton
public class NotFoundExceptionHandler implements ExceptionHandler<NotFoundException, HttpResponse<?>> {

    private final ProblemResponses problems;

    public NotFoundExceptionHandler(ProblemResponses problems) {
        this.problems = problems;
    }

    @Override
    public HttpResponse<?> handle(HttpRequest request, NotFoundException exception) {
        return problems.of(request, HttpStatus.NOT_FOUND, exception.getMessage());
    }
}
