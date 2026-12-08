package com.msmepulse.dao;

import com.msmepulse.exception.AppException;
import com.msmepulse.exception.DuplicateRecordException;
import com.msmepulse.model.Category;
import com.msmepulse.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class CategoryDAO {

    public long create(Connection conn, Category category) throws SQLException {
        String sql = "INSERT INTO categories (business_id, name, active) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, category.getBusinessId());
            ps.setString(2, category.getName());
            ps.setBoolean(3, category.isActive());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    long id = rs.getLong(1);
                    category.setId(id);
                    return id;
                }
            }
            throw new SQLException("Creating category failed, no ID obtained.");
        } catch (SQLException e) {
            if ("23000".equals(e.getSQLState()) && e.getErrorCode() == 1062) {
                throw new DuplicateRecordException("name", "Category already exists.");
            }
            throw e;
        }
    }

    public long create(Category category) {
        try (Connection conn = DBConnection.getConnection()) {
            return create(conn, category);
        } catch (SQLException e) {
            throw new AppException("Unable to create category.", e);
        }
    }

    public Category findById(long categoryId, long businessId) {
        String sql = "SELECT id, business_id, name, active FROM categories WHERE id = ? AND business_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, categoryId);
            ps.setLong(2, businessId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Category c = new Category();
                    c.setId(rs.getLong("id"));
                    c.setBusinessId(rs.getLong("business_id"));
                    c.setName(rs.getString("name"));
                    c.setActive(rs.getBoolean("active"));
                    return c;
                }
                return null;
            }
        } catch (SQLException e) {
            throw new AppException("Unable to load category.", e);
        }
    }

    public List<Category> listActiveByBusiness(long businessId) {
        String sql = "SELECT id, business_id, name, active FROM categories WHERE business_id = ? AND active = TRUE ORDER BY name ASC";
        List<Category> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, businessId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Category c = new Category();
                    c.setId(rs.getLong("id"));
                    c.setBusinessId(rs.getLong("business_id"));
                    c.setName(rs.getString("name"));
                    c.setActive(rs.getBoolean("active"));
                    list.add(c);
                }
            }
            return list;
        } catch (SQLException e) {
            throw new AppException("Unable to load categories.", e);
        }
    }
}
