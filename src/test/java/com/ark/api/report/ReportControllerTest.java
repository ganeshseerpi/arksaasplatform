package com.ark.api.report;

import com.ark.api.ApiTestSupport;
import io.micronaut.http.HttpStatus;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Seed (all via the API):
 * <pre>
 * Alpha (USD)  Jane CONTRIBUTION     2025-12-15  1000.00   (before the period)
 *              Jane CONTRIBUTION     2026-01-10   500.00
 *              John CONTRIBUTION     2026-01-20   300.00
 *              Jane CONTRIBUTION     2026-02-01   999.00   (deleted)
 *              Jane MANAGEMENT_FEE   2026-03-05    25.50
 *              Jane INTEREST_INCOME  2026-03-31    10.00   (last day of the period)
 *              Jane DISTRIBUTION     2026-04-01   100.00   (after the period)
 * Beta (EUR)   John CONTRIBUTION     2026-02-14   200.00
 *              John GENERAL_EXPENSE  2026-02-20   200.00   (John nets to 0 in Beta)
 * Gamma (USD)  INACTIVE, no transactions.   Delta (USD): deleted.   John: INACTIVE after seeding.
 * </pre>
 */
@MicronautTest(transactional = false)
class ReportControllerTest extends ApiTestSupport {

    private long alpha;
    private long beta;
    private long gamma;
    private long delta;
    private long jane;
    private long john;

    @BeforeEach
    void seed() {
        alpha = create("/v1/funds", Map.of("name", "Alpha", "baseCurrency", "USD"));
        beta = create("/v1/funds", Map.of("name", "Beta", "baseCurrency", "EUR"));
        gamma = create("/v1/funds", Map.of("name", "Gamma", "baseCurrency", "USD"));
        delta = create("/v1/funds", Map.of("name", "Delta", "baseCurrency", "USD"));
        jane = create("/v1/investors", Map.of("name", "Jane"));
        john = create("/v1/investors", Map.of("name", "John"));

        tx(alpha, jane, "CONTRIBUTION", "2025-12-15", "1000.00", "USD");
        tx(alpha, jane, "CONTRIBUTION", "2026-01-10", "500.00", "USD");
        tx(alpha, john, "CONTRIBUTION", "2026-01-20", "300.00", "USD");
        long deleted = tx(alpha, jane, "CONTRIBUTION", "2026-02-01", "999.00", "USD");
        tx(alpha, jane, "MANAGEMENT_FEE", "2026-03-05", "25.50", "USD");
        tx(alpha, jane, "INTEREST_INCOME", "2026-03-31", "10.00", "USD");
        tx(alpha, jane, "DISTRIBUTION", "2026-04-01", "100.00", "USD");
        tx(beta, john, "CONTRIBUTION", "2026-02-14", "200.00", "EUR");
        tx(beta, john, "GENERAL_EXPENSE", "2026-02-20", "200.00", "EUR");

        delete("/v1/fund-transactions/" + deleted);
        delete("/v1/funds/" + delta);
        put("/v1/funds/" + gamma, Map.of("name", "Gamma", "baseCurrency", "USD", "status", "INACTIVE"), Map.class);
        put("/v1/investors/" + john, Map.of("name", "John", "status", "INACTIVE"), Map.class);
    }

    // ---- fund activity

    @Test
    void fundActivityTotalsEveryLiveFundForTheInclusivePeriod() {
        Map<String, Object> page = list("/v1/reports/fund-activity?dateFrom=2026-01-01&dateTo=2026-03-31");

        assertEquals(3L, totalItems(page));
        List<Map<String, Object>> rows = items(page);
        assertEquals(List.of("Alpha", "Beta", "Gamma"), rows.stream().map(r -> r.get("fundName")).toList());
        assertEquals(activity(alpha, "Alpha", "USD", "800.00", "10.00", "0.00", "0.00", "25.50", "810.00", "25.50", "784.50", 4),
                rows.get(0));
        assertEquals(activity(beta, "Beta", "EUR", "200.00", "0.00", "0.00", "200.00", "0.00", "200.00", "200.00", "0.00", 2),
                rows.get(1));
        assertEquals(activity(gamma, "Gamma", "USD", "0.00", "0.00", "0.00", "0.00", "0.00", "0.00", "0.00", "0.00", 0),
                rows.get(2));
    }

    @Test
    void fundActivityFiltersAndPages() {
        String base = "/v1/reports/fund-activity?dateFrom=2026-01-01&dateTo=2026-03-31";

        assertEquals(List.of(alpha, gamma), fundIds(list(base + "&fundId=" + alpha + "&fundId=" + gamma)));
        assertEquals(List.of(gamma), fundIds(list(base + "&status=INACTIVE")));
        Map<String, Object> second = list(base + "&page=1&size=1");
        assertEquals(List.of(beta), fundIds(second));
        assertEquals(3L, totalItems(second));
        assertEquals(List.of(), fundIds(list(base + "&fundId=" + delta)), "deleted funds never appear");
    }

    @Test
    void fundActivityRejectsBadPeriods() {
        assertEquals(HttpStatus.BAD_REQUEST, error(() -> list("/v1/reports/fund-activity?dateFrom=2026-01-01")).getStatus());
        assertProblem(error(() -> list("/v1/reports/fund-activity?dateFrom=2026-03-01&dateTo=2026-01-01")),
                HttpStatus.BAD_REQUEST, "date range");
        assertEquals(HttpStatus.BAD_REQUEST,
                error(() -> list("/v1/reports/fund-activity?dateFrom=2026-01-01&dateTo=2026-03-31&size=101")).getStatus());
    }

    // ---- investor balances

    @Test
    void investorBalancesAsOfADateHideZeroPositionsByDefault() {
        Map<String, Object> page = list("/v1/reports/investor-balances?asOf=2026-03-31");

        assertEquals(List.of(
                balance(jane, "Jane", alpha, "Alpha", "USD", "1484.50", "2026-03-31"),
                balance(john, "John", alpha, "Alpha", "USD", "300.00", "2026-01-20")), items(page));
        assertEquals(2L, totalItems(page));

        assertEquals(List.of(
                balance(john, "John", alpha, "Alpha", "USD", "300.00", "2026-01-20"),
                balance(john, "John", beta, "Beta", "EUR", "0.00", "2026-02-20")),
                items(list("/v1/reports/investor-balances?asOf=2026-03-31&investorId=" + john + "&includeZero=true")));
        assertEquals(List.of(balance(john, "John", beta, "Beta", "EUR", "0.00", "2026-02-20")),
                items(list("/v1/reports/investor-balances?asOf=2026-03-31&fundId=" + beta + "&includeZero=true")));
        assertEquals(List.of(balance(jane, "Jane", alpha, "Alpha", "USD", "1000.00", "2025-12-15")),
                items(list("/v1/reports/investor-balances?asOf=2025-12-31")));
    }

    @Test
    void investorBalancesDefaultToTodayAndValidateParameters() {
        String today = LocalDate.now(ZoneOffset.UTC).toString();
        assertEquals(items(list("/v1/reports/investor-balances?asOf=" + today)), items(list("/v1/reports/investor-balances")));
        assertEquals(HttpStatus.BAD_REQUEST, error(() -> list("/v1/reports/investor-balances?asOf=yesterday")).getStatus());
        assertEquals(HttpStatus.BAD_REQUEST, error(() -> list("/v1/reports/investor-balances?page=-1")).getStatus());
    }

    // ---- monthly flows

    @Test
    void monthlyFlowsIncludeEmptyMonthsAndACumulativeSinceInception() {
        Map<String, Object> flows = list("/v1/funds/" + alpha + "/monthly-flows?from=2026-01&to=2026-04");

        assertEquals("Alpha", flows.get("fundName"));
        assertEquals("USD", flows.get("currency"));
        assertEquals("1000.00", flows.get("openingCumulative"));
        assertEquals(List.of(
                month("2026-01", "800.00", "0.00", "800.00", "1800.00"),
                month("2026-02", "0.00", "0.00", "0.00", "1800.00"),
                month("2026-03", "10.00", "25.50", "-15.50", "1784.50"),
                month("2026-04", "0.00", "100.00", "-100.00", "1684.50")), flows.get("months"));
    }

    @Test
    void monthlyFlowsRejectBadMonthsAndUnknownFunds() {
        String base = "/v1/funds/" + alpha + "/monthly-flows";
        assertProblem(error(() -> list(base + "?from=2026-13&to=2026-12")), HttpStatus.BAD_REQUEST, "YYYY-MM");
        assertEquals(HttpStatus.BAD_REQUEST, error(() -> list(base + "?from=2026-01")).getStatus());
        assertProblem(error(() -> list(base + "?from=2026-05&to=2026-04")), HttpStatus.BAD_REQUEST, "month range");
        assertProblem(error(() -> list(base + "?from=2016-12&to=2026-12")), HttpStatus.BAD_REQUEST, "at most 120 months");
        assertProblem(error(() -> list("/v1/funds/999999/monthly-flows?from=2026-01&to=2026-01")),
                HttpStatus.NOT_FOUND, "Fund 999999 not found");
        assertEquals(HttpStatus.NOT_FOUND,
                error(() -> list("/v1/funds/" + delta + "/monthly-flows?from=2026-01&to=2026-01")).getStatus());
    }

    // ---- investor statement

    @Test
    @SuppressWarnings("unchecked")
    void statementHasOpeningRunningAndClosingBalances() {
        Map<String, Object> s = list("/v1/investors/" + jane + "/statement?fundId=" + alpha
                + "&dateFrom=2026-01-01&dateTo=2026-03-31");

        assertEquals("Jane", s.get("investorName"));
        assertEquals("Alpha", s.get("fundName"));
        assertEquals("USD", s.get("currency"));
        assertEquals("2026-01-01", s.get("dateFrom"));
        assertEquals("1000.00", s.get("openingBalance"));
        assertEquals("510.00", s.get("totalCredits"));
        assertEquals("25.50", s.get("totalDebits"));
        assertEquals("1484.50", s.get("closingBalance"));
        Map<String, Object> lines = (Map<String, Object>) s.get("lines");
        assertEquals(3L, totalItems(lines));
        assertEquals(List.of(
                line("2026-01-10", "CONTRIBUTION", "CREDIT", "500.00", "1500.00"),
                line("2026-03-05", "MANAGEMENT_FEE", "DEBIT", "25.50", "1474.50"),
                line("2026-03-31", "INTEREST_INCOME", "CREDIT", "10.00", "1484.50")), withoutIds(items(lines)));
    }

    @Test
    @SuppressWarnings("unchecked")
    void statementRunningBalanceIsRightOnLaterPages() {
        Map<String, Object> s = list("/v1/investors/" + jane + "/statement?fundId=" + alpha
                + "&dateFrom=2026-01-01&dateTo=2026-03-31&page=1&size=2");

        Map<String, Object> lines = (Map<String, Object>) s.get("lines");
        assertEquals(List.of(line("2026-03-31", "INTEREST_INCOME", "CREDIT", "10.00", "1484.50")), withoutIds(items(lines)));
        assertEquals(2, ((Number) lines.get("totalPages")).intValue());
        assertEquals("1484.50", s.get("closingBalance"), "totals cover the whole period, not the page");
    }

    @Test
    @SuppressWarnings("unchecked")
    void statementWorksForInactiveInvestorsAndEmptyPeriods() {
        Map<String, Object> s = list("/v1/investors/" + john + "/statement?fundId=" + alpha
                + "&dateFrom=2026-06-01&dateTo=2026-06-30");

        assertEquals("300.00", s.get("openingBalance"));
        assertEquals("300.00", s.get("closingBalance"));
        assertEquals(0L, totalItems((Map<String, Object>) s.get("lines")));
    }

    @Test
    void statementValidatesParametersAndReferences() {
        String base = "/v1/investors/" + jane + "/statement";
        assertEquals(HttpStatus.BAD_REQUEST, error(() -> list(base + "?dateFrom=2026-01-01&dateTo=2026-03-31")).getStatus());
        assertProblem(error(() -> list(base + "?fundId=" + alpha + "&dateFrom=2026-03-31&dateTo=2026-01-01")),
                HttpStatus.BAD_REQUEST, "date range");
        assertProblem(error(() -> list("/v1/investors/999999/statement?fundId=" + alpha + "&dateFrom=2026-01-01&dateTo=2026-03-31")),
                HttpStatus.NOT_FOUND, "Investor 999999 not found");
        assertProblem(error(() -> list(base + "?fundId=999999&dateFrom=2026-01-01&dateTo=2026-03-31")),
                HttpStatus.NOT_FOUND, "Fund 999999 not found");
    }

    // ---- helpers

    private long create(String uri, Map<String, Object> body) {
        return ((Number) post(uri, body, Map.class).body().get("id")).longValue();
    }

    private long tx(long fund, long investor, String type, String date, String amount, String currency) {
        return create("/v1/fund-transactions", Map.of("fundId", fund, "investorId", investor, "transactionType", type,
                "transactionDate", date, "amount", amount, "currency", currency));
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> items(Map<String, Object> page) {
        return (List<Map<String, Object>>) page.get("items");
    }

    private static List<Long> fundIds(Map<String, Object> page) {
        return items(page).stream().map(r -> ((Number) r.get("fundId")).longValue()).toList();
    }

    private static List<Map<String, Object>> withoutIds(List<Map<String, Object>> rows) {
        return rows.stream().map(r -> {
            Map<String, Object> copy = new HashMap<>(r);
            copy.remove("transactionId");
            return (Map<String, Object>) copy;
        }).toList();
    }

    private static Map<String, Object> activity(long fundId, String name, String currency, String contributions,
                                                String interest, String distributions, String expenses, String fees,
                                                String credits, String debits, String net, int count) {
        Map<String, Object> m = new HashMap<>();
        m.put("fundId", (int) fundId);
        m.put("fundName", name);
        m.put("currency", currency);
        m.put("contributions", contributions);
        m.put("interestIncome", interest);
        m.put("distributions", distributions);
        m.put("generalExpenses", expenses);
        m.put("managementFees", fees);
        m.put("totalCredits", credits);
        m.put("totalDebits", debits);
        m.put("netFlow", net);
        m.put("transactionCount", count);
        return m;
    }

    private static Map<String, Object> balance(long investorId, String investor, long fundId, String fund,
                                               String currency, String balance, String lastActivity) {
        return Map.of("investorId", (int) investorId, "investorName", investor, "fundId", (int) fundId,
                "fundName", fund, "currency", currency, "balance", balance, "lastActivityDate", lastActivity);
    }

    private static Map<String, Object> month(String month, String credits, String debits, String net, String cumulative) {
        return Map.of("month", month, "credits", credits, "debits", debits, "netFlow", net, "cumulativeNet", cumulative);
    }

    private static Map<String, Object> line(String date, String type, String direction, String amount, String running) {
        return Map.of("transactionDate", date, "transactionType", type, "direction", direction, "amount", amount,
                "runningBalance", running);
    }
}
