package com.ark.api.error;

import com.ark.domain.common.InvalidInputException;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.annotation.Produces;
import io.micronaut.http.server.exceptions.ExceptionHandler;
import jakarta.inject.Singleton;

/** InvalidInputException and its subclasses → 400 application/problem+json. */
@Produces
@Singleton
public class InvalidInputExceptionHandler implements ExceptionHandler<InvalidInputException, HttpResponse<?>> {

    private final ProblemResponses problems;

    public InvalidInputExceptionHandler(ProblemResponses problems) {
        this.problems = problems;
    }

    @Override
    public HttpResponse<?> handle(HttpRequest request, InvalidInputException exception) {
        return problems.of(request, HttpStatus.BAD_REQUEST, exception.getMessage());
    }
}
