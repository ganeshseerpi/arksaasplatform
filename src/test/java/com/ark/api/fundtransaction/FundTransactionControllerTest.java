package com.ark.api.fundtransaction;

import com.ark.api.ApiTestSupport;
import com.ark.domain.fundtransaction.Direction;
import com.ark.domain.fundtransaction.TransactionType;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@MicronautTest(transactional = false)
class FundTransactionControllerTest extends ApiTestSupport {

    private long fundId;
    private long investorId;

    @BeforeEach
    void createFundAndInvestor() {
        fundId = createFund("Growth I", "USD");
        investorId = createInvestor("Jane");
    }

    @Test
    void createReturns201WithDerivedDirectionAndFourDecimalAmount() {
        HttpResponse<FundTransactionResponse> response = post("/v1/fund-transactions",
                body(fundId, investorId, "CONTRIBUTION", "2026-12-01", "250000.5", "USD"), FundTransactionResponse.class);

        assertEquals(HttpStatus.CREATED, response.getStatus());
        FundTransactionResponse tx = response.body();
        assertEquals("/v1/fund-transactions/" + tx.id(), response.header("Location"));
        assertEquals(TransactionType.CONTRIBUTION, tx.transactionType());
        assertEquals(Direction.CREDIT, tx.direction());
        assertEquals(LocalDate.of(2026, 12, 1), tx.transactionDate());
        assertEquals("250000.5000", tx.amount());
        assertEquals("USD", tx.currency());
        assertNotNull(tx.createdTime());
    }

    @Test
    void directionInTheRequestIsIgnored() {
        Map<String, Object> body = body(fundId, investorId, "MANAGEMENT_FEE", "2026-12-01", "10", "USD");
        body.put("direction", "CREDIT");

        assertEquals(Direction.DEBIT, post("/v1/fund-transactions", body, FundTransactionResponse.class).body().direction());
    }

    @Test
    void createValidatesBody() {
        assertProblem(error(() -> create("CONTRIBUTION", "-5", "USD")), HttpStatus.BAD_REQUEST, "amount");
        assertProblem(error(() -> create("CONTRIBUTION", "1.23456", "USD")), HttpStatus.BAD_REQUEST, "amount");
        assertProblem(error(() -> create("CONTRIBUTION", "0", "USD")), HttpStatus.BAD_REQUEST, "greater than 0");
        assertProblem(error(() -> create("CONTRIBUTION", "10", "usd")), HttpStatus.BAD_REQUEST, "ISO 4217");
        assertEquals(HttpStatus.BAD_REQUEST, error(() -> create("DISTRUBUTION", "10", "USD")).getStatus());
        Map<String, Object> missingDate = body(fundId, investorId, "CONTRIBUTION", "2026-12-01", "10", "USD");
        missingDate.remove("transactionDate");
        assertEquals(HttpStatus.BAD_REQUEST, error(() -> post("/v1/fund-transactions", missingDate, FundTransactionResponse.class)).getStatus());
    }

    @Test
    void currencyMustMatchTheFund() {
        assertProblem(error(() -> create("CONTRIBUTION", "10", "EUR")), HttpStatus.BAD_REQUEST,
                "doesn't match fund " + fundId + "'s base currency USD");
    }

    @Test
    void missingOrDeletedFundOrInvestorIs404() {
        assertProblem(error(() -> post("/v1/fund-transactions", body(999999, investorId, "CONTRIBUTION", "2026-12-01", "1", "USD"),
                FundTransactionResponse.class)), HttpStatus.NOT_FOUND, "Fund 999999 not found");
        assertProblem(error(() -> post("/v1/fund-transactions", body(fundId, 999999, "CONTRIBUTION", "2026-12-01", "1", "USD"),
                FundTransactionResponse.class)), HttpStatus.NOT_FOUND, "Investor 999999 not found");

        delete("/v1/funds/" + fundId);
        assertEquals(HttpStatus.NOT_FOUND, error(() -> create("CONTRIBUTION", "1", "USD")).getStatus());
    }

    @Test
    void inactiveFundOrInvestorIs409() {
        put("/v1/funds/" + fundId, Map.of("name", "Growth I", "baseCurrency", "USD", "status", "INACTIVE"), Map.class);
        assertProblem(error(() -> create("CONTRIBUTION", "1", "USD")), HttpStatus.CONFLICT, "Fund " + fundId + " is INACTIVE");

        put("/v1/funds/" + fundId, Map.of("name", "Growth I", "baseCurrency", "USD", "status", "ACTIVE"), Map.class);
        put("/v1/investors/" + investorId, Map.of("name", "Jane", "status", "INACTIVE"), Map.class);
        assertProblem(error(() -> create("CONTRIBUTION", "1", "USD")), HttpStatus.CONFLICT, "Investor " + investorId + " is INACTIVE");
    }

    @Test
    void getUpdateDelete() {
        FundTransactionResponse tx = create("CONTRIBUTION", "100", "USD").body();

        assertEquals(tx.id(), get("/v1/fund-transactions/" + tx.id(), FundTransactionResponse.class).id());

        FundTransactionResponse updated = put("/v1/fund-transactions/" + tx.id(),
                body(fundId, investorId, "DISTRIBUTION", "2026-12-05", "40", "USD"), FundTransactionResponse.class);
        assertEquals(TransactionType.DISTRIBUTION, updated.transactionType());
        assertEquals(Direction.DEBIT, updated.direction());
        assertEquals("40.0000", updated.amount());
        assertEquals(ms(tx.createdTime()), ms(updated.createdTime()));
        assertTrue(updated.updatedTime().isAfter(tx.updatedTime()));

        assertEquals(HttpStatus.NO_CONTENT, delete("/v1/fund-transactions/" + tx.id()));
        assertEquals(HttpStatus.NOT_FOUND, error(() -> get("/v1/fund-transactions/" + tx.id(), FundTransactionResponse.class)).getStatus());
        assertEquals(HttpStatus.NOT_FOUND, error(() -> delete("/v1/fund-transactions/" + tx.id())).getStatus());
        assertEquals(HttpStatus.NOT_FOUND, error(() -> put("/v1/fund-transactions/" + tx.id(),
                body(fundId, investorId, "CONTRIBUTION", "2026-12-05", "1", "USD"), FundTransactionResponse.class)).getStatus());
        assertNotNull(queryValue("SELECT deleted_time FROM fund_transaction WHERE id = " + tx.id()));
    }

    @Test
    void listFiltersOnEveryField() {
        long otherFund = createFund("Value I", "EUR");
        long otherInvestor = createInvestor("John");
        long t1 = id(post("/v1/fund-transactions", body(fundId, investorId, "CONTRIBUTION", "2026-12-01", "1000", "USD"), FundTransactionResponse.class));
        long t2 = id(post("/v1/fund-transactions", body(fundId, otherInvestor, "MANAGEMENT_FEE", "2026-12-10", "50", "USD"), FundTransactionResponse.class));
        long t3 = id(post("/v1/fund-transactions", body(otherFund, investorId, "INTEREST_INCOME", "2026-12-20", "75.5", "EUR"), FundTransactionResponse.class));
        long t4 = id(post("/v1/fund-transactions", body(fundId, investorId, "DISTRIBUTION", "2026-12-31", "300", "USD"), FundTransactionResponse.class));
        long deleted = id(post("/v1/fund-transactions", body(fundId, investorId, "CONTRIBUTION", "2026-12-15", "999", "USD"), FundTransactionResponse.class));
        delete("/v1/fund-transactions/" + deleted);

        String base = "/v1/fund-transactions";
        assertEquals(List.of(t4, t3, t2, t1), ids(list(base)), "default: newest created first, deleted excluded");
        assertEquals(List.of(t3, t1), ids(list(base + "?id=" + t1 + "&id=" + t3)));
        assertEquals(List.of(t4, t2, t1), ids(list(base + "?fundId=" + fundId)));
        assertEquals(List.of(t4, t3, t1), ids(list(base + "?investorId=" + investorId)));
        assertEquals(List.of(t4, t1), ids(list(base + "?fundId=" + fundId + "&investorId=" + investorId)));
        assertEquals(List.of(t4, t2), ids(list(base + "?transactionType=MANAGEMENT_FEE&transactionType=DISTRIBUTION")));
        assertEquals(List.of(t3, t1), ids(list(base + "?direction=CREDIT")));
        assertEquals(List.of(t4, t2), ids(list(base + "?direction=DEBIT")));
        assertEquals(List.of(t3), ids(list(base + "?currency=EUR")));
        assertEquals(List.of(t4, t3, t2), ids(list(base + "?amountMin=50&amountMax=300")), "amount range is inclusive");
        assertEquals(List.of(t3, t2), ids(list(base + "?dateFrom=2026-12-10&dateTo=2026-12-20")), "date range is inclusive");

        FundTransactionResponse second = get(base + "/" + t2, FundTransactionResponse.class);
        assertEquals(List.of(t4, t3, t2), ids(list(base + "?createdFrom=" + q(ms(second.createdTime())))));
        assertEquals(List.of(t1), ids(list(base + "?createdTo=" + q(ms(second.createdTime())))), "createdTo is exclusive");

        assertEquals(HttpStatus.BAD_REQUEST, error(() -> list(base + "?amountMin=10&amountMax=5")).getStatus());
        assertEquals(HttpStatus.BAD_REQUEST, error(() -> list(base + "?dateFrom=2026-12-31&dateTo=2026-12-01")).getStatus());
        assertEquals(HttpStatus.BAD_REQUEST, error(() -> list(base + "?direction=SIDEWAYS")).getStatus());
        assertEquals(HttpStatus.BAD_REQUEST, error(() -> list(base + "?transactionType=BONUS")).getStatus());
    }

    @Test
    void listSortsByTransactionDateAndTimes() {
        long late = id(create("CONTRIBUTION", "1", "USD", "2026-12-31"));
        long early = id(create("CONTRIBUTION", "1", "USD", "2026-12-01"));
        long middle = id(create("CONTRIBUTION", "1", "USD", "2026-12-15"));
        put("/v1/fund-transactions/" + late, body(fundId, investorId, "CONTRIBUTION", "2026-12-31", "2", "USD"), Map.class);

        String base = "/v1/fund-transactions";
        assertEquals(List.of(middle, early, late), ids(list(base)));
        assertEquals(List.of(early, middle, late), ids(list(base + "?sort=transactionDate,asc")));
        assertEquals(List.of(late, middle, early), ids(list(base + "?sort=transactionDate,desc")));
        assertEquals(List.of(late, early, middle), ids(list(base + "?sort=createdTime,asc")));
        assertEquals(List.of(late, middle, early), ids(list(base + "?sort=updatedTime,desc")));
        assertProblem(error(() -> list(base + "?sort=amount,desc")), HttpStatus.BAD_REQUEST, "Cannot sort by 'amount'");
    }

    private HttpResponse<FundTransactionResponse> create(String type, String amount, String currency) {
        return create(type, amount, currency, "2026-12-01");
    }

    private HttpResponse<FundTransactionResponse> create(String type, String amount, String currency, String date) {
        return post("/v1/fund-transactions", body(fundId, investorId, type, date, amount, currency), FundTransactionResponse.class);
    }

    private static long id(HttpResponse<FundTransactionResponse> response) {
        return response.body().id();
    }

    private static Map<String, Object> body(long fund, long investor, String type, String date, String amount, String currency) {
        Map<String, Object> body = new HashMap<>();
        body.put("fundId", fund);
        body.put("investorId", investor);
        body.put("transactionType", type);
        body.put("transactionDate", date);
        body.put("amount", amount);
        body.put("currency", currency);
        return body;
    }

    private long createFund(String name, String currency) {
        return ((Number) post("/v1/funds", Map.of("name", name, "baseCurrency", currency), Map.class).body().get("id")).longValue();
    }

    private long createInvestor(String name) {
        return ((Number) post("/v1/investors", Map.of("name", name), Map.class).body().get("id")).longValue();
    }
}
