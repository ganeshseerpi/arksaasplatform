package com.ark.api.error;

import com.ark.domain.common.ConflictException;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.annotation.Produces;
import io.micronaut.http.server.exceptions.ExceptionHandler;
import jakarta.inject.Singleton;

/** ConflictException and its subclasses → 409 application/problem+json. */
@Produces
@Singleton
public class ConflictExceptionHandler implements ExceptionHandler<ConflictException, HttpResponse<?>> {

    private final ProblemResponses problems;

    public ConflictExceptionHandler(ProblemResponses problems) {
        this.problems = problems;
    }

    @Override
    public HttpResponse<?> handle(HttpRequest request, ConflictException exception) {
        return problems.of(request, HttpStatus.CONFLICT, exception.getMessage());
    }
}
