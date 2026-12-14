package com.ark.api;

import io.micronaut.context.annotation.Property;
import io.micronaut.http.client.HttpClient;
import io.micronaut.http.client.annotation.Client;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The `dev` sample data (db/seed) still loads on top of the current schema and gives the documented numbers.
 * Uses its own in-memory database so the other tests keep their empty tables and Flyway history.
 */
@MicronautTest(environments = "dev", transactional = false)
@Property(name = "datasources.default.url",
        value = "jdbc:h2:mem:sampledata;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1")
class SampleDataTest {

    @Inject
    @Client("/")
    HttpClient httpClient;

    @Test
    void sampleDataIsLoadedWithoutDeletedRows() {
        assertEquals(4, totalItems("/v1/funds"));
        assertEquals(5, totalItems("/v1/investors"));
        assertEquals(18, totalItems("/v1/fund-transactions"));
        assertEquals(1, totalItems("/v1/funds?status=INACTIVE"));
    }

    @Test
    void balancesMatchTheNumbersDocumentedInTheSeedScript() {
        assertEquals(Map.of(
                "Jane Doe / Growth Fund I", "231875.00",
                "John Smith / Growth Fund I", "149500.00",
                "Acme Pension Trust / Growth Fund I", "496749.50",
                "Jane Doe / Income Fund II", "74625.00",
                "Acme Pension Trust / Income Fund II", "289500.00",
                "John Smith / Legacy Fund", "10000.00"), balances(""));
        assertEquals("0.00", balances("&includeZero=true").get("Old Investor / Legacy Fund"));
    }

    private Map<String, String> balances(String extra) {
        return items("/v1/reports/investor-balances?asOf=2026-12-31&size=100" + extra).stream().collect(Collectors.toMap(
                row -> row.get("investorName") + " / " + row.get("fundName"), row -> (String) row.get("balance")));
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> items(String uri) {
        return (List<Map<String, Object>>) httpClient.toBlocking().retrieve(uri, Map.class).get("items");
    }

    private long totalItems(String uri) {
        return ((Number) httpClient.toBlocking().retrieve(uri, Map.class).get("totalItems")).longValue();
    }
}
