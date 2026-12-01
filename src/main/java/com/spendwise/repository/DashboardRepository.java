package com.spendwise.repository;

import com.spendwise.web.AccountBalance;
import com.spendwise.web.CategorySpending;
import com.spendwise.web.MonthlyTotals;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.time.LocalDate;
import java.util.List;

@Repository
public class DashboardRepository {

    private final JdbcTemplate jdbcTemplate;

    public DashboardRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public MonthlyTotals findMonthlyTotals(LocalDate start, LocalDate endExclusive) {
        String sql = """
                SELECT COALESCE(SUM(CASE WHEN entry_type = 'INCOME' THEN amount ELSE 0 END), 0) AS income,
                       COALESCE(SUM(CASE WHEN entry_type = 'EXPENSE' THEN amount ELSE 0 END), 0) AS expenses
                FROM ledger_entries
                WHERE entry_date >= ? AND entry_date < ?
                """;
        return jdbcTemplate.queryForObject(sql, (resultSet, rowNumber) -> new MonthlyTotals(
                resultSet.getBigDecimal("income"),
                resultSet.getBigDecimal("expenses")),
                Date.valueOf(start), Date.valueOf(endExclusive));
    }

    public List<CategorySpending> findCategorySpending(LocalDate start, LocalDate endExclusive) {
        String sql = """
                SELECT c.id, c.name, c.color, SUM(e.amount) AS spent
                FROM ledger_entries e
                JOIN categories c ON c.id = e.category_id
                WHERE e.entry_type = 'EXPENSE' AND e.entry_date >= ? AND e.entry_date < ?
                GROUP BY c.id, c.name, c.color
                ORDER BY spent DESC, c.name
                """;
        return jdbcTemplate.query(sql, (resultSet, rowNumber) -> new CategorySpending(
                resultSet.getLong("id"),
                resultSet.getString("name"),
                resultSet.getString("color"),
                resultSet.getBigDecimal("spent")),
                Date.valueOf(start), Date.valueOf(endExclusive));
    }

    public List<AccountBalance> findAccountBalances() {
        String sql = """
                SELECT a.id, a.name,
                       a.opening_balance + COALESCE(SUM(
                           CASE WHEN e.entry_type = 'INCOME' THEN e.amount
                                WHEN e.entry_type = 'EXPENSE' THEN -e.amount
                                ELSE 0 END), 0) AS balance
                FROM accounts a
                LEFT JOIN ledger_entries e ON e.account_id = a.id
                GROUP BY a.id, a.name, a.opening_balance
                ORDER BY a.name
                """;
        return jdbcTemplate.query(sql, (resultSet, rowNumber) -> new AccountBalance(
                resultSet.getLong("id"),
                resultSet.getString("name"),
                resultSet.getBigDecimal("balance")));
    }
}