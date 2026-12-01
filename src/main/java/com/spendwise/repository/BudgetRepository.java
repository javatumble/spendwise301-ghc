package com.spendwise.repository;

import com.spendwise.web.BudgetRequest;
import com.spendwise.web.BudgetStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.time.LocalDate;
import java.util.List;

@Repository
public class BudgetRepository {

    private final JdbcTemplate jdbcTemplate;

    public BudgetRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<BudgetStatus> findStatuses(LocalDate start, LocalDate endExclusive) {
        String sql = """
                SELECT b.category_id, c.name, c.color, b.monthly_limit, b.alert_percent,
                       COALESCE(SUM(e.amount), 0) AS spent
                FROM budgets b
                JOIN categories c ON c.id = b.category_id
                LEFT JOIN ledger_entries e ON e.category_id = b.category_id
                    AND e.entry_type = 'EXPENSE' AND e.entry_date >= ? AND e.entry_date < ?
                GROUP BY b.category_id, c.name, c.color, b.monthly_limit, b.alert_percent
                ORDER BY c.name
                """;
        return jdbcTemplate.query(sql, (resultSet, rowNumber) -> new BudgetStatus(
                resultSet.getLong("category_id"),
                resultSet.getString("name"),
                resultSet.getString("color"),
                resultSet.getBigDecimal("monthly_limit"),
                resultSet.getInt("alert_percent"),
                resultSet.getBigDecimal("spent"),
                null,
                false,
                false), Date.valueOf(start), Date.valueOf(endExclusive));
    }

    public boolean existsForCategory(Long categoryId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM budgets WHERE category_id = ?", Integer.class, categoryId);
        return count != null && count > 0;
    }

    public void insert(BudgetRequest request) {
        jdbcTemplate.update("INSERT INTO budgets (category_id, monthly_limit, alert_percent) VALUES (?, ?, ?)",
                request.categoryId(), request.monthlyLimit(), request.alertPercent());
    }

    public void update(Long categoryId, BudgetRequest request) {
        jdbcTemplate.update("UPDATE budgets SET monthly_limit = ?, alert_percent = ? WHERE category_id = ?",
                request.monthlyLimit(), request.alertPercent(), categoryId);
    }

    public void delete(Long categoryId) {
        jdbcTemplate.update("DELETE FROM budgets WHERE category_id = ?", categoryId);
    }
}