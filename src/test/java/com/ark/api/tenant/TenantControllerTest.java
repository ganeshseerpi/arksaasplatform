package com.ark.api.tenant;

import io.micronaut.core.type.Argument;
import io.micronaut.data.connection.jdbc.advice.DelegatingDataSource;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.client.HttpClient;
import io.micronaut.http.client.annotation.Client;
import io.micronaut.http.client.exceptions.HttpClientResponseException;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Full stack against a throwaway Postgres started by Micronaut Test Resources. */
@MicronautTest(transactional = false)
class TenantControllerTest {

    @Inject
    @Client("/")
    HttpClient httpClient;

    @Inject
    DataSource dataSource;

    @BeforeEach
    void cleanTable() throws SQLException {
        // The injected DataSource is Micronaut's managed proxy; use the real pool outside a transaction.
        DataSource pool = DelegatingDataSource.unwrapDataSource(dataSource);
        try (Connection c = pool.getConnection(); Statement s = c.createStatement()) {
            s.execute("DELETE FROM tenant");
        }
    }

    @Test
    void createReturns201WithLocation() {
        HttpResponse<TenantResponse> response = create("acme");

        assertEquals(HttpStatus.CREATED, response.getStatus());
        TenantResponse body = response.body();
        assertNotNull(body.id());
        assertEquals("acme", body.name());
        assertNotNull(body.createdTime());
        assertEquals(ms(body.createdTime()), ms(body.updatedTime()));
        assertEquals("/tenants/" + body.id(), response.header("Location"));
    }

    @Test
    void createDuplicateReturns409Problem() {
        create("acme");

        HttpClientResponseException e = expectError(() -> create("acme"));

        assertEquals(HttpStatus.CONFLICT, e.getStatus());
        assertProblem(e, "Tenant 'acme' already exists");
    }

    @Test
    void createBlankNameReturns400() {
        HttpClientResponseException e = expectError(() -> create(" "));

        assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
        assertEquals("application/problem+json", e.getResponse().getContentType().orElseThrow().toString());
    }

    @Test
    void getReturns200Or404() {
        Long id = create("acme").body().id();

        assertEquals("acme", client().retrieve(HttpRequest.GET("/tenants/" + id), TenantResponse.class).name());

        HttpClientResponseException e = expectError(
                () -> client().exchange(HttpRequest.GET("/tenants/999999"), TenantResponse.class));
        assertEquals(HttpStatus.NOT_FOUND, e.getStatus());
        assertProblem(e, "Tenant 999999 not found");
    }

    @Test
    void searchFiltersSortsAndPages() {
        create("globex");
        create("acme-west");
        create("Acme");
        create("50%_off");

        Map<String, Object> page = search("?name=acm&page=0&size=1");
        assertEquals(1, ((List<?>) page.get("items")).size());
        assertEquals("Acme", name(page, 0));
        assertEquals(2, ((Number) page.get("totalItems")).intValue());
        assertEquals(2, ((Number) page.get("totalPages")).intValue());

        assertEquals("acme-west", name(search("?name=acm&page=1&size=1"), 0));
        assertEquals(4, ((Number) search("").get("totalItems")).intValue());
        assertEquals("50%_off", name(search("?name=_"), 0));
        assertEquals(1, ((List<?>) search("?name=_").get("items")).size());
    }

    @Test
    void searchWithBadPageSizeReturns400() {
        HttpClientResponseException e = expectError(() -> search("?size=101"));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());

        e = expectError(() -> search("?page=-1"));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
    }

    @Test
    void updateReturns200_404_409() {
        TenantResponse original = create("acme").body();
        Long id = original.id();
        create("globex");

        HttpResponse<TenantResponse> ok = client().exchange(
                HttpRequest.PUT("/tenants/" + id, new UpdateTenantRequest("initech")), TenantResponse.class);
        assertEquals(HttpStatus.OK, ok.getStatus());
        assertEquals("initech", ok.body().name());
        assertEquals(ms(original.createdTime()), ms(ok.body().createdTime()));
        assertTrue(ok.body().updatedTime().isAfter(original.updatedTime()));

        TenantResponse reloaded = client().retrieve(HttpRequest.GET("/tenants/" + id), TenantResponse.class);
        assertEquals(ms(ok.body().updatedTime()), ms(reloaded.updatedTime()));

        HttpClientResponseException conflict = expectError(() -> client().exchange(
                HttpRequest.PUT("/tenants/" + id, new UpdateTenantRequest("globex")), TenantResponse.class));
        assertEquals(HttpStatus.CONFLICT, conflict.getStatus());

        HttpClientResponseException missing = expectError(() -> client().exchange(
                HttpRequest.PUT("/tenants/999999", new UpdateTenantRequest("x")), TenantResponse.class));
        assertEquals(HttpStatus.NOT_FOUND, missing.getStatus());
    }

    @Test
    void deleteReturns204Then404() {
        Long id = create("acme").body().id();

        assertEquals(HttpStatus.NO_CONTENT, client().exchange(HttpRequest.DELETE("/tenants/" + id)).getStatus());

        HttpClientResponseException e = expectError(() -> client().exchange(HttpRequest.DELETE("/tenants/" + id)));
        assertEquals(HttpStatus.NOT_FOUND, e.getStatus());
    }

    private io.micronaut.http.client.BlockingHttpClient client() {
        return httpClient.toBlocking();
    }

    private HttpResponse<TenantResponse> create(String name) {
        return client().exchange(HttpRequest.POST("/tenants", new CreateTenantRequest(name)), TenantResponse.class);
    }

    private Map<String, Object> search(String query) {
        return client().retrieve(HttpRequest.GET("/tenants" + query), Argument.mapOf(String.class, Object.class));
    }

    @SuppressWarnings("unchecked")
    private static String name(Map<String, Object> page, int index) {
        return (String) ((Map<String, Object>) ((List<?>) page.get("items")).get(index)).get("name");
    }

    /** Postgres keeps microseconds; Java's clock may have more. Compare at millisecond precision. */
    private static Instant ms(Instant time) {
        return time.truncatedTo(ChronoUnit.MILLIS);
    }

    private static HttpClientResponseException expectError(Executable call) {
        return assertThrows(HttpClientResponseException.class, call);
    }

    private static void assertProblem(HttpClientResponseException e, String detail) {
        assertEquals("application/problem+json", e.getResponse().getContentType().orElseThrow().toString());
        String body = e.getResponse().getBody(String.class).orElseThrow();
        assertTrue(body.contains(detail), body);
    }
}
