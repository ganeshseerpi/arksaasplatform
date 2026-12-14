package com.ark.adapter.persistence.report;

import com.ark.domain.common.PageBO;
import com.ark.domain.common.PageRequestBO;
import com.ark.domain.fundtransaction.Direction;
import com.ark.domain.fundtransaction.TransactionType;
import com.ark.domain.report.FundActivityBO;
import com.ark.domain.report.FundActivityFilterBO;
import com.ark.domain.report.InvestorBalanceBO;
import com.ark.domain.report.InvestorBalanceFilterBO;
import com.ark.domain.report.MonthlyTotalsBO;
import com.ark.domain.report.PeriodTotalsBO;
import com.ark.domain.report.StatementLineBO;
import io.micronaut.data.jdbc.runtime.JdbcOperations;
import jakarta.inject.Singleton;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/**
 * Plain SQL through {@link JdbcOperations}, so the queries join the service's transaction. Aggregation,
 * filtering, ordering and paging all happen in the database; values are always bound as parameters.
 */
@Singleton
class ReportPersistenceAdapterImpl implements ReportPersistenceAdapter {

    private static final String SIGNED = "CASE t.direction WHEN 'CREDIT' THEN t.amount ELSE -t.amount END";

    private final JdbcOperations jdbc;

    ReportPersistenceAdapterImpl(JdbcOperations jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public PageBO<FundActivityBO> fundActivity(FundActivityFilterBO filter, PageRequestBO page) {
        Sql where = new Sql(" WHERE f.deleted_time IS NULL");
        if (!filter.fundIds().isEmpty()) {
            // Cast: a bare Long[] would be spread into separate varargs parameters.
            where.append(" AND f.id = ANY(?)", (Object) filter.fundIds().toArray(Long[]::new));
        }
        if (filter.status() != null) {
            where.append(" AND f.status = ?", filter.status().name());
        }
        long total = count(new Sql("SELECT COUNT(*) FROM fund f").append(where));

        Sql sql = new Sql("""
                SELECT f.id, f.name, f.base_currency,
                       COALESCE(SUM(t.amount) FILTER (WHERE t.transaction_type = 'CONTRIBUTION'), 0),
                       COALESCE(SUM(t.amount) FILTER (WHERE t.transaction_type = 'INTEREST_INCOME'), 0),
                       COALESCE(SUM(t.amount) FILTER (WHERE t.transaction_type = 'DISTRIBUTION'), 0),
                       COALESCE(SUM(t.amount) FILTER (WHERE t.transaction_type = 'GENERAL_EXPENSE'), 0),
                       COALESCE(SUM(t.amount) FILTER (WHERE t.transaction_type = 'MANAGEMENT_FEE'), 0),
                       COALESCE(SUM(t.amount) FILTER (WHERE t.direction = 'CREDIT'), 0),
                       COALESCE(SUM(t.amount) FILTER (WHERE t.direction = 'DEBIT'), 0),
                       COUNT(t.id)
                FROM fund f
                LEFT JOIN fund_transaction t
                       ON t.fund_id = f.id AND t.deleted_time IS NULL
                      AND t.transaction_date >= ? AND t.transaction_date <= ?""",
                filter.period().from(), filter.period().to())
                .append(where)
                .append(" GROUP BY f.id, f.name, f.base_currency ORDER BY f.name, f.id")
                .append(" LIMIT ? OFFSET ?", page.size(), offset(page));
        List<FundActivityBO> rows = list(sql, rs -> new FundActivityBO(
                rs.getLong(1), rs.getString(2), rs.getString(3),
                rs.getBigDecimal(4), rs.getBigDecimal(5), rs.getBigDecimal(6), rs.getBigDecimal(7),
                rs.getBigDecimal(8), rs.getBigDecimal(9), rs.getBigDecimal(10), rs.getLong(11)));
        return new PageBO<>(rows, page.page(), page.size(), total);
    }

    @Override
    public PageBO<InvestorBalanceBO> investorBalances(InvestorBalanceFilterBO filter, PageRequestBO page) {
        Sql grouped = new Sql("""
                SELECT i.id AS investor_id, i.name AS investor_name, f.id AS fund_id, f.name AS fund_name,
                       f.base_currency AS currency, SUM(%s) AS balance, MAX(t.transaction_date) AS last_activity
                FROM fund_transaction t
                JOIN investor i ON i.id = t.investor_id AND i.deleted_time IS NULL
                JOIN fund f     ON f.id = t.fund_id     AND f.deleted_time IS NULL
                WHERE t.deleted_time IS NULL AND t.transaction_date <= ?""".formatted(SIGNED), filter.asOf());
        if (filter.investorId() != null) {
            grouped.append(" AND t.investor_id = ?", filter.investorId());
        }
        if (filter.fundId() != null) {
            grouped.append(" AND t.fund_id = ?", filter.fundId());
        }
        grouped.append(" GROUP BY i.id, i.name, f.id, f.name, f.base_currency");
        if (!filter.includeZero()) {
            grouped.append(" HAVING SUM(" + SIGNED + ") <> 0");
        }
        long total = count(new Sql("SELECT COUNT(*) FROM (").append(grouped).append(") balances"));

        Sql sql = new Sql("SELECT * FROM (").append(grouped).append(") balances")
                .append(" ORDER BY investor_name, investor_id, fund_name, fund_id LIMIT ? OFFSET ?", page.size(), offset(page));
        List<InvestorBalanceBO> rows = list(sql, rs -> new InvestorBalanceBO(
                rs.getLong("investor_id"), rs.getString("investor_name"), rs.getLong("fund_id"),
                rs.getString("fund_name"), rs.getString("currency"), rs.getBigDecimal("balance"),
                rs.getObject("last_activity", LocalDate.class)));
        return new PageBO<>(rows, page.page(), page.size(), total);
    }

    @Override
    public List<MonthlyTotalsBO> fundMonthlyTotals(Long fundId, LocalDate from, LocalDate to) {
        Sql sql = new Sql("""
                SELECT CAST(DATE_TRUNC('MONTH', t.transaction_date) AS DATE) AS month_start,
                       COALESCE(SUM(t.amount) FILTER (WHERE t.direction = 'CREDIT'), 0),
                       COALESCE(SUM(t.amount) FILTER (WHERE t.direction = 'DEBIT'), 0)
                FROM fund_transaction t
                WHERE t.deleted_time IS NULL AND t.fund_id = ?
                  AND t.transaction_date >= ? AND t.transaction_date <= ?
                GROUP BY CAST(DATE_TRUNC('MONTH', t.transaction_date) AS DATE)
                ORDER BY month_start""", fundId, from, to);
        return list(sql, rs -> new MonthlyTotalsBO(
                YearMonth.from(rs.getObject(1, LocalDate.class)), rs.getBigDecimal(2), rs.getBigDecimal(3)));
    }

    @Override
    public BigDecimal netBefore(Long fundId, Long investorId, LocalDate before) {
        Sql sql = new Sql("SELECT COALESCE(SUM(" + SIGNED + "), 0) FROM fund_transaction t"
                + " WHERE t.deleted_time IS NULL AND t.fund_id = ? AND t.transaction_date < ?", fundId, before);
        if (investorId != null) {
            sql.append(" AND t.investor_id = ?", investorId);
        }
        return list(sql, rs -> rs.getBigDecimal(1)).getFirst();
    }

    @Override
    public PeriodTotalsBO periodTotals(Long fundId, Long investorId, LocalDate from, LocalDate to) {
        Sql sql = new Sql("""
                SELECT COALESCE(SUM(t.amount) FILTER (WHERE t.direction = 'CREDIT'), 0),
                       COALESCE(SUM(t.amount) FILTER (WHERE t.direction = 'DEBIT'), 0),
                       COUNT(*)
                FROM fund_transaction t
                WHERE t.deleted_time IS NULL AND t.fund_id = ? AND t.investor_id = ?
                  AND t.transaction_date >= ? AND t.transaction_date <= ?""", fundId, investorId, from, to);
        return list(sql, rs -> new PeriodTotalsBO(rs.getBigDecimal(1), rs.getBigDecimal(2), rs.getLong(3))).getFirst();
    }

    @Override
    public List<StatementLineBO> statementLines(Long fundId, Long investorId, LocalDate from, LocalDate to,
                                                BigDecimal openingBalance, PageRequestBO page) {
        // The window runs over the whole period before LIMIT/OFFSET apply, so every page's balances are right.
        Sql sql = new Sql("""
                SELECT t.id, t.transaction_date, t.transaction_type, t.direction, t.amount,
                       CAST(? AS NUMERIC(19,2)) + SUM(%s) OVER (ORDER BY t.transaction_date, t.id) AS running_balance
                FROM fund_transaction t
                WHERE t.deleted_time IS NULL AND t.fund_id = ? AND t.investor_id = ?
                  AND t.transaction_date >= ? AND t.transaction_date <= ?
                ORDER BY t.transaction_date, t.id
                LIMIT ? OFFSET ?""".formatted(SIGNED),
                openingBalance, fundId, investorId, from, to, page.size(), offset(page));
        return list(sql, rs -> new StatementLineBO(
                rs.getLong(1), rs.getObject(2, LocalDate.class), TransactionType.valueOf(rs.getString(3)),
                Direction.valueOf(rs.getString(4)), rs.getBigDecimal(5), rs.getBigDecimal(6)));
    }

    private static long offset(PageRequestBO page) {
        return (long) page.page() * page.size();
    }

    private long count(Sql sql) {
        return list(sql, rs -> rs.getLong(1)).getFirst();
    }

    private <T> List<T> list(Sql sql, RowMapper<T> mapper) {
        return jdbc.prepareStatement(sql.text.toString(), statement -> {
            bind(statement, sql.params);
            try (ResultSet rs = statement.executeQuery()) {
                List<T> rows = new ArrayList<>();
                while (rs.next()) {
                    rows.add(mapper.map(rs));
                }
                return rows;
            }
        });
    }

    private static void bind(PreparedStatement statement, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            Object value = params.get(i);
            if (value instanceof Long[] ids) {
                statement.setArray(i + 1, statement.getConnection().createArrayOf("bigint", ids));
            } else {
                statement.setObject(i + 1, value);
            }
        }
    }

    @FunctionalInterface
    private interface RowMapper<T> {
        T map(ResultSet rs) throws SQLException;
    }

    /** SQL text plus its positional parameters, built up together so they can't get out of step. */
    private static final class Sql {
        private final StringBuilder text;
        private final List<Object> params = new ArrayList<>();

        Sql(String text, Object... params) {
            this.text = new StringBuilder(text);
            this.params.addAll(List.of(params));
        }

        Sql append(String more, Object... moreParams) {
            text.append(more);
            params.addAll(List.of(moreParams));
            return this;
        }

        Sql append(Sql other) {
            text.append(other.text);
            params.addAll(other.params);
            return this;
        }
    }
}
