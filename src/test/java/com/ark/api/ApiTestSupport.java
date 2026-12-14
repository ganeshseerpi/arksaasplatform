package com.ark.api;

import io.micronaut.core.type.Argument;
import io.micronaut.data.connection.jdbc.advice.DelegatingDataSource;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.client.BlockingHttpClient;
import io.micronaut.http.client.HttpClient;
import io.micronaut.http.client.annotation.Client;
import io.micronaut.http.client.exceptions.HttpClientResponseException;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.function.Executable;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Helpers for API tests running the full stack against the in-memory H2 database. Subclasses add
 * {@code @MicronautTest(transactional = false)}. Every test starts with empty fund/investor/transaction tables.
 */
public abstract class ApiTestSupport {

    @Inject
    @Client("/")
    protected HttpClient httpClient;

    @Inject
    protected DataSource dataSource;

    @BeforeEach
    void cleanTables() {
        sql("DELETE FROM fund_transaction", "DELETE FROM investor", "DELETE FROM fund");
    }

    protected BlockingHttpClient client() {
        return httpClient.toBlocking();
    }

    protected <T> HttpResponse<T> post(String uri, Object body, Class<T> type) {
        return client().exchange(HttpRequest.POST(uri, body), type);
    }

    protected <T> T put(String uri, Object body, Class<T> type) {
        return client().retrieve(HttpRequest.PUT(uri, body), type);
    }

    protected <T> T get(String uri, Class<T> type) {
        return client().retrieve(HttpRequest.GET(uri), type);
    }

    protected HttpStatus delete(String uri) {
        return client().exchange(HttpRequest.DELETE(uri)).getStatus();
    }

    /** GET a list endpoint as a generic map (items, page, size, totalItems, totalPages). */
    protected Map<String, Object> list(String uriWithQuery) {
        return client().retrieve(HttpRequest.GET(uriWithQuery), Argument.mapOf(String.class, Object.class));
    }

    @SuppressWarnings("unchecked")
    protected static List<Long> ids(Map<String, Object> page) {
        return ((List<Map<String, Object>>) page.get("items")).stream()
                .map(item -> ((Number) item.get("id")).longValue()).toList();
    }

    protected static long totalItems(Map<String, Object> page) {
        return ((Number) page.get("totalItems")).longValue();
    }

    protected static HttpClientResponseException error(Executable call) {
        return assertThrows(HttpClientResponseException.class, call);
    }

    /** Asserts status, problem+json content type and that the body mentions {@code text}. */
    protected static void assertProblem(HttpClientResponseException e, HttpStatus status, String text) {
        assertEquals(status, e.getStatus());
        assertEquals("application/problem+json", e.getResponse().getContentType().orElseThrow().toString());
        String body = e.getResponse().getBody(String.class).orElse("");
        assertTrue(body.contains(text), () -> "expected '" + text + "' in " + body);
    }

    /** The database keeps microseconds; Java's clock may have more. */
    protected static Instant ms(Instant time) {
        return time.truncatedTo(ChronoUnit.MILLIS);
    }

    /** ISO-8601 instant safe to put in a query string. */
    protected static String q(Instant time) {
        return time.toString().replace("+", "%2B");
    }

    /** Runs SQL outside any managed transaction (the injected DataSource is Micronaut's proxy). */
    protected void sql(String... statements) {
        try (Connection c = DelegatingDataSource.unwrapDataSource(dataSource).getConnection();
             Statement s = c.createStatement()) {
            for (String statement : statements) {
                s.execute(statement);
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    protected Object queryValue(String sql) {
        try (Connection c = DelegatingDataSource.unwrapDataSource(dataSource).getConnection();
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery(sql)) {
            return rs.next() ? rs.getObject(1) : null;
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }
}
