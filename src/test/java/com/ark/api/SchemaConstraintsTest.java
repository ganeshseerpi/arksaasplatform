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

    // H2 SQLStates.
    private static final String CHECK_VIOLATION = "23513";
    /** Inserting a row whose referenced (parent) row doesn't exist. */
    private static final String FOREIGN_KEY_VIOLATION = "23506";
    /** Deleting or updating a parent row that is still referenced (ON DELETE/UPDATE RESTRICT). */
    private static final String RESTRICT_VIOLATION = "23503";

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
        assertEquals("1.01", queryValue("SELECT CAST(amount AS VARCHAR) FROM fund_transaction WHERE amount <> 100"));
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

    // Fund name / investor email uniqueness has no DB rule (H2 has no partial indexes): the services check it
    // (FundServiceImplTest, InvestorServiceImplTest, and the 409 cases in the controller tests).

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
