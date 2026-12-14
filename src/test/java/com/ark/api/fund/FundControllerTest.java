package com.ark.api.fund;

import com.ark.api.ApiTestSupport;
import com.ark.domain.common.Status;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@MicronautTest(transactional = false)
class FundControllerTest extends ApiTestSupport {

    @Test
    void createReturns201WithLocationAndDefaults() {
        HttpResponse<FundResponse> response = post("/v1/funds", Map.of("name", "Growth I", "baseCurrency", "USD"), FundResponse.class);

        assertEquals(HttpStatus.CREATED, response.getStatus());
        FundResponse fund = response.body();
        assertEquals("/v1/funds/" + fund.id(), response.header("Location"));
        assertEquals("Growth I", fund.name());
        assertEquals("USD", fund.baseCurrency());
        assertEquals(Status.ACTIVE, fund.status());
        assertNotNull(fund.createdTime());
        assertEquals(ms(fund.createdTime()), ms(fund.updatedTime()));
    }

    @Test
    void createValidatesBody() {
        assertProblem(error(() -> createFund(" ", "USD")), HttpStatus.BAD_REQUEST, "name");
        assertProblem(error(() -> createFund("Growth I", "usd")), HttpStatus.BAD_REQUEST, "ISO 4217");
        assertEquals(HttpStatus.BAD_REQUEST, error(() -> post("/v1/funds",
                Map.of("name", "Growth I", "baseCurrency", "USD", "status", "PAUSED"), FundResponse.class)).getStatus());
    }

    @Test
    void duplicateNameIs409UntilTheOldFundIsDeleted() {
        FundResponse first = createFund("Growth I", "USD");

        assertProblem(error(() -> createFund("Growth I", "EUR")), HttpStatus.CONFLICT, "Fund 'Growth I' already exists");

        assertEquals(HttpStatus.NO_CONTENT, delete("/v1/funds/" + first.id()));
        assertEquals(HttpStatus.CREATED, post("/v1/funds", Map.of("name", "Growth I", "baseCurrency", "USD"), FundResponse.class).getStatus());
    }

    @Test
    void softDeleteHidesTheFundButKeepsTheRow() {
        FundResponse fund = createFund("Growth I", "USD");

        assertEquals(HttpStatus.NO_CONTENT, delete("/v1/funds/" + fund.id()));

        assertProblem(error(() -> get("/v1/funds/" + fund.id(), FundResponse.class)), HttpStatus.NOT_FOUND, "Fund " + fund.id() + " not found");
        assertEquals(HttpStatus.NOT_FOUND, error(() -> delete("/v1/funds/" + fund.id())).getStatus());
        assertEquals(HttpStatus.NOT_FOUND, error(() -> put("/v1/funds/" + fund.id(),
                new UpdateFundRequest("x", "USD", Status.ACTIVE), FundResponse.class)).getStatus());
        assertEquals(0L, totalItems(list("/v1/funds")));
        assertEquals(List.of(), list("/v1/funds").get("items"), "empty pages still have an items array");
        assertNotNull(queryValue("SELECT deleted_time FROM fund WHERE id = " + fund.id()));
    }

    @Test
    void updateReplacesFieldsAndBumpsUpdatedTime() {
        FundResponse fund = createFund("Growth I", "USD");

        FundResponse updated = put("/v1/funds/" + fund.id(), new UpdateFundRequest("Growth II", "EUR", Status.INACTIVE), FundResponse.class);

        assertEquals("Growth II", updated.name());
        assertEquals("EUR", updated.baseCurrency());
        assertEquals(Status.INACTIVE, updated.status());
        assertEquals(ms(fund.createdTime()), ms(updated.createdTime()));
        assertTrue(updated.updatedTime().isAfter(fund.updatedTime()));
        assertEquals(HttpStatus.NOT_FOUND, error(() -> put("/v1/funds/999999",
                new UpdateFundRequest("x", "USD", Status.ACTIVE), FundResponse.class)).getStatus());
    }

    @Test
    void updateToAnotherFundsNameIs409() {
        createFund("Growth I", "USD");
        FundResponse other = createFund("Value I", "USD");

        assertProblem(error(() -> put("/v1/funds/" + other.id(), new UpdateFundRequest("Growth I", "USD", Status.ACTIVE),
                FundResponse.class)), HttpStatus.CONFLICT, "already exists");
    }

    @Test
    void currencyChangeAndDeleteAreBlockedByTransactions() {
        FundResponse fund = createFund("Growth I", "USD");
        long txId = createTransaction(fund.id());

        assertProblem(error(() -> put("/v1/funds/" + fund.id(), new UpdateFundRequest("Growth I", "EUR", Status.ACTIVE),
                FundResponse.class)), HttpStatus.CONFLICT, "base currency can't change");
        assertProblem(error(() -> delete("/v1/funds/" + fund.id())), HttpStatus.CONFLICT, "has transactions");

        delete("/v1/fund-transactions/" + txId);
        assertEquals(HttpStatus.CONFLICT, error(() -> put("/v1/funds/" + fund.id(),
                new UpdateFundRequest("Growth I", "EUR", Status.ACTIVE), FundResponse.class)).getStatus(),
                "deleted transactions still pin the currency");
        assertEquals(HttpStatus.NO_CONTENT, delete("/v1/funds/" + fund.id()));
    }

    @Test
    void listFiltersByIdStatusAndTimes() {
        FundResponse a = createFund("A", "USD");
        FundResponse b = createFund("B", "USD");
        FundResponse c = createFund("C", "EUR");
        put("/v1/funds/" + c.id(), new UpdateFundRequest("C", "EUR", Status.INACTIVE), FundResponse.class);

        assertEquals(List.of(c.id(), a.id()), ids(list("/v1/funds?id=" + a.id() + "&id=" + c.id())));
        assertEquals(List.of(c.id()), ids(list("/v1/funds?status=INACTIVE")));
        assertEquals(List.of(b.id(), a.id()), ids(list("/v1/funds?status=ACTIVE")));
        assertEquals(List.of(c.id(), b.id()), ids(list("/v1/funds?createdFrom=" + q(ms(b.createdTime())))));
        assertEquals(List.of(a.id()), ids(list("/v1/funds?createdTo=" + q(ms(b.createdTime())))), "createdTo is exclusive");
        FundResponse cNow = get("/v1/funds/" + c.id(), FundResponse.class);
        assertEquals(List.of(c.id()), ids(list("/v1/funds?updatedFrom=" + q(ms(cNow.updatedTime())))));
    }

    @Test
    void listSortsByDatesNewestFirstByDefault() {
        FundResponse a = createFund("A", "USD");
        FundResponse b = createFund("B", "USD");
        FundResponse c = createFund("C", "USD");
        put("/v1/funds/" + a.id(), new UpdateFundRequest("A2", "USD", Status.ACTIVE), FundResponse.class);

        assertEquals(List.of(c.id(), b.id(), a.id()), ids(list("/v1/funds")));
        assertEquals(List.of(a.id(), b.id(), c.id()), ids(list("/v1/funds?sort=createdTime,asc")));
        assertEquals(List.of(a.id(), b.id(), c.id()), ids(list("/v1/funds?sort=createdTime")), "direction defaults to asc");
        assertEquals(List.of(a.id(), c.id(), b.id()), ids(list("/v1/funds?sort=updatedTime,desc")));
    }

    @Test
    void listPagesAndRejectsBadParameters() {
        createFund("A", "USD");
        createFund("B", "USD");
        createFund("C", "USD");

        Map<String, Object> page = list("/v1/funds?page=1&size=2");
        assertEquals(1, ids(page).size());
        assertEquals(3L, totalItems(page));
        assertEquals(2, ((Number) page.get("totalPages")).intValue());

        assertProblem(error(() -> list("/v1/funds?sort=name")), HttpStatus.BAD_REQUEST, "Cannot sort by 'name'");
        assertProblem(error(() -> list("/v1/funds?sort=createdTime,up")), HttpStatus.BAD_REQUEST, "asc");
        assertProblem(error(() -> list("/v1/funds?createdFrom=2026-12-02T00:00:00Z&createdTo=2026-12-01T00:00:00Z")),
                HttpStatus.BAD_REQUEST, "created range");
        assertEquals(HttpStatus.BAD_REQUEST, error(() -> list("/v1/funds?size=101")).getStatus());
        assertEquals(HttpStatus.BAD_REQUEST, error(() -> list("/v1/funds?status=PAUSED")).getStatus());
        assertEquals(HttpStatus.BAD_REQUEST, error(() -> list("/v1/funds?createdFrom=yesterday")).getStatus());
    }

    private FundResponse createFund(String name, String currency) {
        return post("/v1/funds", new CreateFundRequest(name, currency, null), FundResponse.class).body();
    }

    private long createTransaction(Long fundId) {
        Map<?, ?> investor = post("/v1/investors", Map.of("name", "Jane"), Map.class).body();
        Map<?, ?> tx = post("/v1/fund-transactions", Map.of("fundId", fundId, "investorId", investor.get("id"),
                "transactionType", "CONTRIBUTION", "transactionDate", "2026-12-01", "amount", "100", "currency", "USD"),
                Map.class).body();
        return ((Number) tx.get("id")).longValue();
    }
}
