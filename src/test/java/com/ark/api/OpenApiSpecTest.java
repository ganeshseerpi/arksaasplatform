package com.ark.api;

import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.client.HttpClient;
import io.micronaut.http.client.annotation.Client;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The generated spec and Swagger UI are served, and docs/openapi.yml matches what the code generates. */
@MicronautTest
class OpenApiSpecTest {

    @Inject
    @Client("/")
    HttpClient httpClient;

    @Test
    void specAndSwaggerUiAreServed() {
        String spec = httpClient.toBlocking().retrieve("/swagger/openapi.yml");
        assertTrue(spec.contains("operationId: createFundTransaction"));

        HttpResponse<String> ui = httpClient.toBlocking().exchange(HttpRequest.GET("/swagger-ui/index.html"), String.class);
        assertEquals(HttpStatus.OK, ui.getStatus());
    }

    @Test
    void committedSpecIsUpToDate() throws IOException {
        String served = httpClient.toBlocking().retrieve("/swagger/openapi.yml");
        String committed = Files.readString(Path.of("docs/openapi.yml"));
        assertEquals(committed, served, "docs/openapi.yml is stale: run ./gradlew updateOpenApiSpec and commit it");
    }
}
