package com.msmepulse.dao;

import com.msmepulse.exception.AppException;
import com.msmepulse.model.CategoryTotal;
import com.msmepulse.model.Expense;
import com.msmepulse.util.DBConnection;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ExpenseDAO {

    public long create(Expense expense) {
        String sql = """
                INSERT INTO expenses (business_id, category, amount, expense_date, description, created_by)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, expense.getBusinessId());
            ps.setString(2, expense.getCategory());
            ps.setBigDecimal(3, expense.getAmount());
            ps.setDate(4, Date.valueOf(expense.getExpenseDate()));
            ps.setString(5, expense.getDescription());
            ps.setLong(6, expense.getCreatedBy());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    long id = rs.getLong(1);
                    expense.setId(id);
                    return id;
                }
            }
            throw new SQLException("Creating expense failed, no ID obtained.");
        } catch (SQLException e) {
            throw new AppException("Unable to save expense.", e);
        }
    }

    public boolean update(Expense expense, long businessId) {
        String sql = """
                UPDATE expenses
                SET category = ?, amount = ?, expense_date = ?, description = ?
                WHERE id = ? AND business_id = ?
                """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, expense.getCategory());
            ps.setBigDecimal(2, expense.getAmount());
            ps.setDate(3, Date.valueOf(expense.getExpenseDate()));
            ps.setString(4, expense.getDescription());
            ps.setLong(5, expense.getId());
            ps.setLong(6, businessId);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new AppException("Unable to update expense.", e);
        }
    }

    public Expense findById(long expenseId, long businessId) {
        String sql = """
                SELECT e.id, e.business_id, e.category, e.amount, e.expense_date, e.description,
                       e.created_by, u.full_name AS created_by_name, e.created_at
                FROM expenses e
                LEFT JOIN users u ON u.id = e.created_by
                WHERE e.id = ? AND e.business_id = ?
                """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, expenseId);
            ps.setLong(2, businessId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (SQLException e) {
            throw new AppException("Unable to load expense.", e);
        }
    }

    public List<Expense> list(long businessId, LocalDate from, LocalDate to, String category, String search) {
        StringBuilder sql = new StringBuilder("""
                SELECT e.id, e.business_id, e.category, e.amount, e.expense_date, e.description,
                       e.created_by, u.full_name AS created_by_name, e.created_at
                FROM expenses e
                LEFT JOIN users u ON u.id = e.created_by
                WHERE e.business_id = ?
                """);
        List<Object> params = new ArrayList<>();
        params.add(businessId);
        if (from != null) {
            sql.append(" AND e.expense_date >= ? ");
            params.add(Date.valueOf(from));
        }
        if (to != null) {
            sql.append(" AND e.expense_date <= ? ");
            params.add(Date.valueOf(to));
        }
        if (category != null && !category.isBlank() && !"ALL".equalsIgnoreCase(category)) {
            sql.append(" AND e.category = ? ");
            params.add(category.trim());
        }
        if (search != null && !search.isBlank()) {
            sql.append(" AND (e.description LIKE ? OR e.category LIKE ?) ");
            String pattern = "%" + search.trim() + "%";
            params.add(pattern);
            params.add(pattern);
        }
        sql.append(" ORDER BY e.expense_date DESC, e.id DESC ");

        List<Expense> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new AppException("Unable to load expenses.", e);
        }
    }

    public List<CategoryTotal> totalsByCategory(long businessId, LocalDate from, LocalDate to) {
        StringBuilder sql = new StringBuilder("""
                SELECT category, COUNT(*) AS cnt, COALESCE(SUM(amount), 0) AS total
                FROM expenses
                WHERE business_id = ?
                """);
        List<Object> params = new ArrayList<>();
        params.add(businessId);
        if (from != null) {
            sql.append(" AND expense_date >= ? ");
            params.add(Date.valueOf(from));
        }
        if (to != null) {
            sql.append(" AND expense_date <= ? ");
            params.add(Date.valueOf(to));
        }
        sql.append(" GROUP BY category ORDER BY total DESC ");

        List<CategoryTotal> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new CategoryTotal(
                            rs.getString("category"),
                            rs.getInt("cnt"),
                            rs.getBigDecimal("total")
                    ));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new AppException("Unable to summarize expenses.", e);
        }
    }

    public BigDecimal sumByDateRange(long businessId, LocalDate from, LocalDate to) {
        StringBuilder sql = new StringBuilder("SELECT COALESCE(SUM(amount), 0) FROM expenses WHERE business_id = ? ");
        List<Object> params = new ArrayList<>();
        params.add(businessId);
        if (from != null) {
            sql.append(" AND expense_date >= ? ");
            params.add(Date.valueOf(from));
        }
        if (to != null) {
            sql.append(" AND expense_date <= ? ");
            params.add(Date.valueOf(to));
        }
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO;
            }
        } catch (SQLException e) {
            throw new AppException("Unable to total expenses.", e);
        }
    }

    private Expense mapRow(ResultSet rs) throws SQLException {
        Expense e = new Expense();
        e.setId(rs.getLong("id"));
        e.setBusinessId(rs.getLong("business_id"));
        e.setCategory(rs.getString("category"));
        e.setAmount(rs.getBigDecimal("amount"));
        Date d = rs.getDate("expense_date");
        if (d != null) {
            e.setExpenseDate(d.toLocalDate());
        }
        e.setDescription(rs.getString("description"));
        e.setCreatedBy(rs.getLong("created_by"));
        e.setCreatedByName(rs.getString("created_by_name"));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) {
            e.setCreatedAt(ts.toLocalDateTime());
        }
        return e;
    }
}
