package com.ark.api;

import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * The database's own safety net, tested with plain SQL (bypassing the services): these constraints
 * must hold even if application code has a bug.
 */
@MicronautTest(transactional = false)
class SchemaConstraintsTest extends ApiTestSupport {

    private static final String CHECK_VIOLATION = "23514";
    private static final String FOREIGN_KEY_VIOLATION = "23503";
    /** Postgres reports a blocked ON DELETE/UPDATE RESTRICT with its own code, not 23503. */
    private static final String RESTRICT_VIOLATION = "23001";
    private static final String UNIQUE_VIOLATION = "23505";

    @BeforeEach
    void seed() {
        sql("INSERT INTO fund (id, name, base_currency) VALUES (1, 'Growth I', 'USD')",
            "INSERT INTO investor (id, name) VALUES (1, 'Jane')",
            "INSERT INTO fund_transaction (fund_id, investor_id, transaction_type, direction, transaction_date, amount, currency)"
                    + " VALUES (1, 1, 'CONTRIBUTION', 'CREDIT', '2026-12-01', 100, 'USD')");
    }

    @Test
    void transactionCurrencyMustMatchFund() {
        assertSqlState(FOREIGN_KEY_VIOLATION, tx("CONTRIBUTION", "CREDIT", "100", "EUR"));
    }

    @Test
    void amountMustBePositive() {
        assertSqlState(CHECK_VIOLATION, tx("CONTRIBUTION", "CREDIT", "0", "USD"));
    }

    @Test
    void typeMustBeKnownAndDirectionMustMatchIt() {
        assertSqlState(CHECK_VIOLATION, tx("DISTRUBUTION", "DEBIT", "1", "USD"));
        assertSqlState(CHECK_VIOLATION, tx("CONTRIBUTION", "DEBIT", "1", "USD"));
        assertSqlState(CHECK_VIOLATION, tx("MANAGEMENT_FEE", "CREDIT", "1", "USD"));
    }

    @Test
    void amountIsStoredWithTwoDecimals() {
        sql(tx("CONTRIBUTION", "CREDIT", "1.005", "USD"));
        assertEquals("1.01", queryValue("SELECT amount::text FROM fund_transaction WHERE amount <> 100"));
    }

    @Test
    void fundAndInvestorWithTransactionsCantBePhysicallyDeleted() {
        assertSqlState(RESTRICT_VIOLATION, "DELETE FROM fund WHERE id = 1");
        assertSqlState(RESTRICT_VIOLATION, "DELETE FROM investor WHERE id = 1");
    }

    @Test
    void usedFundCurrencyCantChange() {
        assertSqlState(RESTRICT_VIOLATION, "UPDATE fund SET base_currency = 'EUR' WHERE id = 1");
    }

    @Test
    void namesAndEmailsAreUniqueAmongLiveRowsOnly() {
        assertSqlState(UNIQUE_VIOLATION, "INSERT INTO fund (name, base_currency) VALUES ('Growth I', 'USD')");

        sql("UPDATE fund SET deleted_time = now() WHERE id = 1",
            "INSERT INTO fund (name, base_currency) VALUES ('Growth I', 'USD')");
        assertEquals(2L, ((Number) queryValue("SELECT COUNT(*) FROM fund WHERE name = 'Growth I'")).longValue());

        sql("INSERT INTO investor (name, email) VALUES ('A', 'a@example.com')");
        assertSqlState(UNIQUE_VIOLATION, "INSERT INTO investor (name, email) VALUES ('B', 'a@example.com')");
        sql("INSERT INTO investor (name) VALUES ('No email 1')", "INSERT INTO investor (name) VALUES ('No email 2')");
    }

    @Test
    void statusAndCurrencyFormatAreChecked() {
        assertSqlState(CHECK_VIOLATION, "INSERT INTO fund (name, base_currency, status) VALUES ('X', 'USD', 'PAUSED')");
        assertSqlState(CHECK_VIOLATION, "INSERT INTO fund (name, base_currency) VALUES ('Y', 'usd')");
        assertSqlState(CHECK_VIOLATION, "INSERT INTO investor (name, status) VALUES ('Z', 'DELETED')");
    }

    private static String tx(String type, String direction, String amount, String currency) {
        return "INSERT INTO fund_transaction (fund_id, investor_id, transaction_type, direction, transaction_date, amount, currency)"
                + " VALUES (1, 1, '" + type + "', '" + direction + "', '2026-12-01', " + amount + ", '" + currency + "')";
    }

    private void assertSqlState(String expectedState, String statement) {
        IllegalStateException e = assertThrows(IllegalStateException.class, () -> sql(statement));
        SQLException sqlException = assertInstanceOf(SQLException.class, e.getCause());
        assertEquals(expectedState, sqlException.getSQLState(), sqlException.getMessage());
    }
}
