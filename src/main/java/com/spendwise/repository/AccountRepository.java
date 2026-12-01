package com.spendwise.repository;

import com.spendwise.web.AccountOption;
import com.spendwise.web.AccountRecord;
import com.spendwise.web.AccountRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class AccountRepository {

    private final JdbcTemplate jdbcTemplate;

    public AccountRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<AccountOption> findActiveOptions() {
        return jdbcTemplate.query(
                "SELECT id, name FROM accounts WHERE active = TRUE ORDER BY name",
                (resultSet, rowNumber) -> new AccountOption(
                        resultSet.getLong("id"), resultSet.getString("name")));
    }

    public boolean isActive(Long id) {
        Integer matches = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM accounts WHERE id = ? AND active = TRUE", Integer.class, id);
        return matches != null && matches > 0;
    }

    public List<AccountRecord> findAll() {
        return jdbcTemplate.query("SELECT id, name, account_type, opening_balance, active FROM accounts ORDER BY name",
                (resultSet, rowNumber) -> new AccountRecord(
                        resultSet.getLong("id"), resultSet.getString("name"),
                        resultSet.getString("account_type"), resultSet.getBigDecimal("opening_balance"),
                        resultSet.getBoolean("active")));
    }

    public void insert(AccountRequest request) {
        jdbcTemplate.update("INSERT INTO accounts (name, account_type, opening_balance, active) VALUES (?, ?, ?, ?)",
                request.name().trim(), request.accountType(), request.openingBalance(), request.active());
    }

    public boolean exists(Long id) {
        Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM accounts WHERE id = ?", Integer.class, id);
        return count != null && count > 0;
    }

    public boolean hasEntries(Long id) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM ledger_entries WHERE account_id = ?", Integer.class, id);
        return count != null && count > 0;
    }

    public void update(Long id, AccountRequest request) {
        jdbcTemplate.update("""
                UPDATE accounts SET name = ?, account_type = ?, opening_balance = ?, active = ? WHERE id = ?
                """, request.name().trim(), request.accountType(), request.openingBalance(), request.active(), id);
    }

    public void deactivate(Long id) {
        jdbcTemplate.update("UPDATE accounts SET active = FALSE WHERE id = ?", id);
    }

    public void delete(Long id) {
        jdbcTemplate.update("DELETE FROM accounts WHERE id = ?", id);
    }
}