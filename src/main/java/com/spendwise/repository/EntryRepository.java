package com.spendwise.repository;

import com.spendwise.web.EntryResponse;
import com.spendwise.web.EntryRequest;
import com.spendwise.web.EntryPage;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Repository
public class EntryRepository {

    private final JdbcTemplate jdbcTemplate;

    public EntryRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public EntryPage search(LocalDate from, LocalDate to, Long accountId, Long categoryId,
                            String entryType, String merchant, String sort,
                            String direction, int page, int size) {
        List<Object> filters = new ArrayList<>();
        String whereClause = buildWhereClause(from, to, accountId, categoryId, entryType, merchant, filters);
        Long totalElements = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM ledger_entries e" + whereClause,
                Long.class,
                filters.toArray());

        String sortColumn = "amount".equals(sort) ? "e.amount" : "e.entry_date";
        String sql = """
                  SELECT e.id, e.account_id, e.category_id, a.name AS account_name, c.name AS category_name,
                      e.merchant, e.description, e.created_by, e.amount, e.entry_date, e.entry_type
                FROM ledger_entries e
                JOIN accounts a ON a.id = e.account_id
                JOIN categories c ON c.id = e.category_id
                """ + whereClause + " ORDER BY " + sortColumn + " " + direction
                + ", e.id DESC LIMIT ? OFFSET ?";
        List<Object> pageParameters = new ArrayList<>(filters);
        pageParameters.add(size);
        pageParameters.add((long) page * size);

        List<EntryResponse> entries = jdbcTemplate.query(sql, (resultSet, rowNumber) -> new EntryResponse(
                resultSet.getLong("id"),
            resultSet.getLong("account_id"),
            resultSet.getLong("category_id"),
                resultSet.getString("account_name"),
                resultSet.getString("category_name"),
                resultSet.getString("merchant"),
            resultSet.getString("description"),
                resultSet.getString("created_by"),
                resultSet.getBigDecimal("amount"),
                resultSet.getDate("entry_date").toLocalDate(),
                resultSet.getString("entry_type")
        ), pageParameters.toArray());
        int totalPages = totalElements == 0 ? 0 : (int) ((totalElements + size - 1) / size);
        return new EntryPage(entries, page, size, totalElements, totalPages);
    }

    public void update(Long id, EntryRequest request) {
        jdbcTemplate.update("""
                UPDATE ledger_entries
                SET account_id = ?, category_id = ?, entry_type = ?, amount = ?,
                    entry_date = ?, merchant = ?, description = ?
                WHERE id = ?
                """,
                request.accountId(), request.categoryId(), request.entryType(), request.amount(),
                Date.valueOf(request.entryDate()), request.merchant(), request.description(), id);
    }

    public String findCreator(Long id) {
        return jdbcTemplate.queryForObject("SELECT created_by FROM ledger_entries WHERE id = ?", String.class, id);
    }

    public boolean exists(Long id) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM ledger_entries WHERE id = ?", Integer.class, id);
        return count != null && count > 0;
    }

    public void delete(Long id) {
        jdbcTemplate.update("DELETE FROM ledger_entries WHERE id = ?", id);
    }

    private String buildWhereClause(LocalDate from, LocalDate to, Long accountId, Long categoryId,
                                    String entryType, String merchant, List<Object> parameters) {
        StringBuilder where = new StringBuilder(" WHERE 1 = 1");
        if (from != null) {
            where.append(" AND e.entry_date >= ?");
            parameters.add(Date.valueOf(from));
        }
        if (to != null) {
            where.append(" AND e.entry_date <= ?");
            parameters.add(Date.valueOf(to));
        }
        if (accountId != null) {
            where.append(" AND e.account_id = ?");
            parameters.add(accountId);
        }
        if (categoryId != null) {
            where.append(" AND e.category_id = ?");
            parameters.add(categoryId);
        }
        if (entryType != null) {
            where.append(" AND e.entry_type = ?");
            parameters.add(entryType);
        }
        if (merchant != null && !merchant.isBlank()) {
            where.append(" AND LOWER(COALESCE(e.merchant, '')) LIKE ?");
            parameters.add("%" + merchant.trim().toLowerCase() + "%");
        }
        return where.toString();
    }

    public void insert(EntryRequest request) {
        String sql = """
                INSERT INTO ledger_entries
                    (account_id, category_id, entry_type, amount, entry_date, merchant, description, created_by)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;
        jdbcTemplate.update(sql,
                request.accountId(),
                request.categoryId(),
                request.entryType(),
                request.amount(),
                Date.valueOf(request.entryDate()),
                request.merchant(),
                request.description(),
                request.createdBy());
    }

            public List<EntryResponse> findForExport(LocalDate from, LocalDate to, Long accountId, Long categoryId,
                                 String entryType, String merchant, String sort, String direction) {
            List<Object> filters = new ArrayList<>();
            String whereClause = buildWhereClause(from, to, accountId, categoryId, entryType, merchant, filters);
            String sortColumn = "amount".equals(sort) ? "e.amount" : "e.entry_date";
            String sql = """
                SELECT e.id, e.account_id, e.category_id, a.name AS account_name, c.name AS category_name,
                       e.merchant, e.description, e.created_by, e.amount, e.entry_date, e.entry_type
                FROM ledger_entries e
                JOIN accounts a ON a.id = e.account_id
                JOIN categories c ON c.id = e.category_id
                """ + whereClause + " ORDER BY " + sortColumn + " " + direction + ", e.id DESC";
            return jdbcTemplate.query(sql, (resultSet, rowNumber) -> new EntryResponse(
                resultSet.getLong("id"), resultSet.getLong("account_id"), resultSet.getLong("category_id"),
                resultSet.getString("account_name"), resultSet.getString("category_name"),
                resultSet.getString("merchant"), resultSet.getString("description"),
                resultSet.getString("created_by"), resultSet.getBigDecimal("amount"),
                resultSet.getDate("entry_date").toLocalDate(), resultSet.getString("entry_type")),
                filters.toArray());
            }
}