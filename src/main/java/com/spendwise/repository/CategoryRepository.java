package com.spendwise.repository;

import com.spendwise.web.CategoryOption;
import com.spendwise.web.CategoryRecord;
import com.spendwise.web.CategoryRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class CategoryRepository {

    private final JdbcTemplate jdbcTemplate;

    public CategoryRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<CategoryOption> findOptions() {
        return jdbcTemplate.query(
                "SELECT id, name, kind FROM categories ORDER BY name",
                (resultSet, rowNumber) -> new CategoryOption(
                        resultSet.getLong("id"),
                        resultSet.getString("name"),
                        resultSet.getString("kind")));
    }

    public Optional<String> findKind(Long id) {
        return jdbcTemplate.query(
                        "SELECT kind FROM categories WHERE id = ?",
                        (resultSet, rowNumber) -> resultSet.getString("kind"),
                        id)
                .stream()
                .findFirst();
    }

    public List<CategoryRecord> findAll() {
        return jdbcTemplate.query("SELECT id, name, kind, color FROM categories ORDER BY name",
                (resultSet, rowNumber) -> new CategoryRecord(
                        resultSet.getLong("id"), resultSet.getString("name"),
                        resultSet.getString("kind"), resultSet.getString("color")));
    }

    public void insert(CategoryRequest request) {
        jdbcTemplate.update("INSERT INTO categories (name, kind, color) VALUES (?, ?, ?)",
                request.name().trim(), request.kind(), blankToNull(request.color()));
    }

    public boolean exists(Long id) {
        Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM categories WHERE id = ?", Integer.class, id);
        return count != null && count > 0;
    }

    public boolean hasEntries(Long id) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM ledger_entries WHERE category_id = ?", Integer.class, id);
        return count != null && count > 0;
    }

    public void update(Long id, CategoryRequest request) {
        jdbcTemplate.update("UPDATE categories SET name = ?, kind = ?, color = ? WHERE id = ?",
                request.name().trim(), request.kind(), blankToNull(request.color()), id);
    }

    public void delete(Long id) {
        jdbcTemplate.update("DELETE FROM categories WHERE id = ?", id);
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}