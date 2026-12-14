package com.ark.api.investor;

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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@MicronautTest(transactional = false)
class InvestorControllerTest extends ApiTestSupport {

    @Test
    void createReturns201WithLocationAndDefaults() {
        HttpResponse<InvestorResponse> response = post("/v1/investors",
                new CreateInvestorRequest("Jane Doe", "jane@example.com", null), InvestorResponse.class);

        assertEquals(HttpStatus.CREATED, response.getStatus());
        InvestorResponse investor = response.body();
        assertEquals("/v1/investors/" + investor.id(), response.header("Location"));
        assertEquals("jane@example.com", investor.email());
        assertEquals(Status.ACTIVE, investor.status());
        assertNotNull(investor.createdTime());
    }

    @Test
    void createValidatesBody() {
        assertProblem(error(() -> createInvestor("", null)), HttpStatus.BAD_REQUEST, "name");
        assertProblem(error(() -> createInvestor("Jane", "not-an-email")), HttpStatus.BAD_REQUEST, "email");
    }

    @Test
    void emailIsUniqueAmongLiveInvestorsAndOptional() {
        InvestorResponse jane = createInvestor("Jane", "jane@example.com");
        createInvestor("No Email 1", null);
        createInvestor("No Email 2", null);

        assertProblem(error(() -> createInvestor("Other", "jane@example.com")), HttpStatus.CONFLICT,
                "email 'jane@example.com' already exists");

        delete("/v1/investors/" + jane.id());
        assertEquals("jane@example.com", createInvestor("Jane again", "jane@example.com").email());
    }

    @Test
    void updateReplacesFieldsIncludingClearingEmail() {
        InvestorResponse jane = createInvestor("Jane", "jane@example.com");
        InvestorResponse john = createInvestor("John", "john@example.com");

        InvestorResponse updated = put("/v1/investors/" + jane.id(),
                new UpdateInvestorRequest("Jane D", null, Status.INACTIVE), InvestorResponse.class);
        assertEquals("Jane D", updated.name());
        assertNull(updated.email());
        assertEquals(Status.INACTIVE, updated.status());
        assertTrue(updated.updatedTime().isAfter(jane.updatedTime()));

        assertEquals(HttpStatus.CONFLICT, error(() -> put("/v1/investors/" + jane.id(),
                new UpdateInvestorRequest("Jane", "john@example.com", Status.ACTIVE), InvestorResponse.class)).getStatus());
        assertEquals(HttpStatus.NOT_FOUND, error(() -> put("/v1/investors/999999",
                new UpdateInvestorRequest("x", null, Status.ACTIVE), InvestorResponse.class)).getStatus());
        assertEquals(HttpStatus.BAD_REQUEST, error(() -> put("/v1/investors/" + john.id(),
                Map.of("name", "John"), InvestorResponse.class)).getStatus(), "status is required on update");
    }

    @Test
    void deleteIsSoftAndBlockedByLiveTransactions() {
        InvestorResponse jane = createInvestor("Jane", null);
        Map<?, ?> fund = post("/v1/funds", Map.of("name", "Growth I", "baseCurrency", "USD"), Map.class).body();
        Map<?, ?> tx = post("/v1/fund-transactions", Map.of("fundId", fund.get("id"), "investorId", jane.id(),
                "transactionType", "CONTRIBUTION", "transactionDate", "2026-12-01", "amount", "100", "currency", "USD"),
                Map.class).body();

        assertProblem(error(() -> delete("/v1/investors/" + jane.id())), HttpStatus.CONFLICT, "has transactions");

        delete("/v1/fund-transactions/" + tx.get("id"));
        assertEquals(HttpStatus.NO_CONTENT, delete("/v1/investors/" + jane.id()));
        assertEquals(HttpStatus.NOT_FOUND, error(() -> get("/v1/investors/" + jane.id(), InvestorResponse.class)).getStatus());
        assertNotNull(queryValue("SELECT deleted_time FROM investor WHERE id = " + jane.id()));
    }

    @Test
    void listFiltersAndSorts() {
        InvestorResponse a = createInvestor("A", null);
        InvestorResponse b = createInvestor("B", null);
        InvestorResponse c = createInvestor("C", null);
        put("/v1/investors/" + a.id(), new UpdateInvestorRequest("A", null, Status.INACTIVE), InvestorResponse.class);

        assertEquals(List.of(c.id(), b.id(), a.id()), ids(list("/v1/investors")));
        assertEquals(List.of(a.id(), b.id(), c.id()), ids(list("/v1/investors?sort=createdTime,asc")));
        assertEquals(List.of(a.id(), c.id(), b.id()), ids(list("/v1/investors?sort=updatedTime,desc")));
        assertEquals(List.of(a.id()), ids(list("/v1/investors?status=INACTIVE")));
        assertEquals(List.of(c.id(), b.id()), ids(list("/v1/investors?id=" + b.id() + "&id=" + c.id())));
        assertEquals(List.of(c.id(), b.id()), ids(list("/v1/investors?createdFrom=" + q(ms(b.createdTime())))));
        assertEquals(HttpStatus.BAD_REQUEST, error(() -> list("/v1/investors?sort=email")).getStatus());
    }

    private InvestorResponse createInvestor(String name, String email) {
        return post("/v1/investors", new CreateInvestorRequest(name, email, null), InvestorResponse.class).body();
    }
}
