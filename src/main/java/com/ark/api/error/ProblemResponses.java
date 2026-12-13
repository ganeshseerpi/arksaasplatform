package com.ark.api.error;

import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.problem.HttpStatusType;
import io.micronaut.problem.ThrowableProblemHandler;
import jakarta.inject.Singleton;
import org.zalando.problem.Problem;

/**
 * Builds RFC 7807 problem+json responses for domain exceptions. Our domain exception messages are
 * written for API clients, so they go in {@code detail}. (Micronaut hides other exception messages.)
 */
@Singleton
public class ProblemResponses {

    private final ThrowableProblemHandler problemHandler;

    public ProblemResponses(ThrowableProblemHandler problemHandler) {
        this.problemHandler = problemHandler;
    }

    public HttpResponse<?> of(HttpRequest<?> request, HttpStatus status, String detail) {
        return problemHandler.handle(request, Problem.builder()
                .withTitle(status.getReason())
                .withStatus(new HttpStatusType(status))
                .withDetail(detail)
                .build());
    }
}
