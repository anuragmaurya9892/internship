package com.msmepulse.dao;

import com.msmepulse.exception.AppException;
import com.msmepulse.model.Business;
import com.msmepulse.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class BusinessDAO {

    public long create(Connection conn, Business business) throws SQLException {
        String sql = """
                INSERT INTO businesses (name, business_type, address, phone, email, status)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, business.getName());
            ps.setString(2, business.getBusinessType());
            ps.setString(3, business.getAddress());
            ps.setString(4, business.getPhone());
            ps.setString(5, business.getEmail());
            ps.setString(6, business.getStatus() != null ? business.getStatus() : "ACTIVE");
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    long id = rs.getLong(1);
                    business.setId(id);
                    return id;
                }
            }
            throw new SQLException("Creating business failed, no ID obtained.");
        }
    }

    public Business findById(long id) {
        String sql = "SELECT id, name, business_type, address, phone, email, status, created_at FROM businesses WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (SQLException e) {
            throw new AppException("Unable to load business profile.", e);
        }
    }

    public boolean update(Business business) {
        String sql = """
                UPDATE businesses
                SET name = ?, business_type = ?, address = ?, phone = ?, email = ?
                WHERE id = ?
                """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, business.getName());
            ps.setString(2, business.getBusinessType());
            ps.setString(3, business.getAddress());
            ps.setString(4, business.getPhone());
            ps.setString(5, business.getEmail());
            ps.setLong(6, business.getId());
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new AppException("Unable to update business profile.", e);
        }
    }

    public boolean updateStatus(Connection conn, long businessId, String status) throws SQLException {
        String sql = "UPDATE businesses SET status = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setLong(2, businessId);
            return ps.executeUpdate() == 1;
        }
    }

    public List<Business> listAllWithSummary(String search, String statusFilter) {
        StringBuilder sql = new StringBuilder("""
                SELECT b.id, b.name, b.business_type, b.address, b.phone, b.email, b.status, b.created_at,
                       (SELECT u.full_name FROM users u WHERE u.business_id = b.id AND u.role = 'OWNER' ORDER BY u.id LIMIT 1) AS owner_name,
                       (SELECT u.email FROM users u WHERE u.business_id = b.id AND u.role = 'OWNER' ORDER BY u.id LIMIT 1) AS owner_email,
                       (SELECT COUNT(*) FROM users u WHERE u.business_id = b.id) AS user_count,
                       (SELECT COUNT(*) FROM products p WHERE p.business_id = b.id) AS product_count
                FROM businesses b
                WHERE NOT EXISTS (
                    SELECT 1 FROM users u WHERE u.business_id = b.id AND u.role = 'ADMIN'
                )
                """);
        List<Object> params = new ArrayList<>();
        if (search != null && !search.isBlank()) {
            sql.append(" AND (b.name LIKE ? OR b.email LIKE ? OR b.business_type LIKE ?) ");
            String pattern = "%" + search.trim() + "%";
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }
        if (statusFilter != null && !statusFilter.isBlank() && !"ALL".equalsIgnoreCase(statusFilter)) {
            sql.append(" AND b.status = ? ");
            params.add(statusFilter.trim().toUpperCase());
        }
        sql.append(" ORDER BY b.created_at DESC ");

        List<Business> results = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Business b = mapRow(rs);
                    b.setOwnerName(rs.getString("owner_name"));
                    b.setOwnerEmail(rs.getString("owner_email"));
                    b.setUserCount(rs.getInt("user_count"));
                    b.setProductCount(rs.getInt("product_count"));
                    results.add(b);
                }
            }
            return results;
        } catch (SQLException e) {
            throw new AppException("Unable to load registered businesses.", e);
        }
    }

    private Business mapRow(ResultSet rs) throws SQLException {
        Business b = new Business();
        b.setId(rs.getLong("id"));
        b.setName(rs.getString("name"));
        b.setBusinessType(rs.getString("business_type"));
        b.setAddress(rs.getString("address"));
        b.setPhone(rs.getString("phone"));
        b.setEmail(rs.getString("email"));
        b.setStatus(rs.getString("status"));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) {
            b.setCreatedAt(ts.toLocalDateTime());
        }
        return b;
    }
}
