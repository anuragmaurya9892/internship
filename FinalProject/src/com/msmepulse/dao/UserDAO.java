package com.msmepulse.dao;

import com.msmepulse.exception.AppException;
import com.msmepulse.exception.DuplicateRecordException;
import com.msmepulse.model.User;
import com.msmepulse.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;

public class UserDAO {

    public User findByEmail(String email) {
        String sql = """
                SELECT id, business_id, full_name, email, password_hash, mobile, role, status, created_at
                FROM users
                WHERE email = ?
                """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email.trim().toLowerCase());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (SQLException e) {
            throw new AppException("Unable to lookup user account.", e);
        }
    }

    public User findByIdAndBusiness(long userId, long businessId) {
        String sql = """
                SELECT id, business_id, full_name, email, password_hash, mobile, role, status, created_at
                FROM users
                WHERE id = ? AND business_id = ?
                """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setLong(2, businessId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (SQLException e) {
            throw new AppException("Unable to load user account.", e);
        }
    }

    public User findById(long userId) {
        String sql = """
                SELECT id, business_id, full_name, email, password_hash, mobile, role, status, created_at
                FROM users
                WHERE id = ?
                """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (SQLException e) {
            throw new AppException("Unable to load user account.", e);
        }
    }

    public boolean updatePasswordHash(Connection conn, long userId, String passwordHash) throws SQLException {
        String sql = "UPDATE users SET password_hash = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, passwordHash);
            ps.setLong(2, userId);
            return ps.executeUpdate() == 1;
        }
    }

    public long create(Connection conn, User user) throws SQLException {
        String sql = """
                INSERT INTO users (business_id, full_name, email, password_hash, mobile, role, status)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, user.getBusinessId());
            ps.setString(2, user.getFullName());
            ps.setString(3, user.getEmail().trim().toLowerCase());
            ps.setString(4, user.getPasswordHash());
            ps.setString(5, user.getMobile());
            ps.setString(6, user.getRole() != null ? user.getRole() : "OWNER");
            ps.setString(7, user.getStatus() != null ? user.getStatus() : "ACTIVE");
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    long id = rs.getLong(1);
                    user.setId(id);
                    return id;
                }
            }
            throw new SQLException("Creating user failed, no ID obtained.");
        } catch (SQLException e) {
            if ("23000".equals(e.getSQLState()) && e.getErrorCode() == 1062) {
                throw new DuplicateRecordException("email", "An account with this email address already exists.");
            }
            throw e;
        }
    }

    public long create(User user) {
        try (Connection conn = DBConnection.getConnection()) {
            return create(conn, user);
        } catch (SQLException e) {
            throw new AppException("Unable to create user account.", e);
        }
    }

    public boolean updateStatus(long userId, String status) {
        String sql = "UPDATE users SET status = ? WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setLong(2, userId);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new AppException("Unable to update user status.", e);
        }
    }

    public int updateStatusByBusiness(Connection conn, long businessId, String status) throws SQLException {
        String sql = "UPDATE users SET status = ? WHERE business_id = ? AND role = 'OWNER'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setLong(2, businessId);
            return ps.executeUpdate();
        }
    }

    public User findPrimaryAdmin() {
        String sql = """
                SELECT id, business_id, full_name, email, password_hash, mobile, role, status, created_at
                FROM users
                WHERE role = 'ADMIN' AND status = 'ACTIVE'
                ORDER BY id ASC
                LIMIT 1
                """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? mapRow(rs) : null;
        } catch (SQLException e) {
            throw new AppException("Unable to load platform administrator contact.", e);
        }
    }

    public User findPrimaryOwnerByBusiness(long businessId) {
        String sql = """
                SELECT id, business_id, full_name, email, password_hash, mobile, role, status, created_at
                FROM users
                WHERE business_id = ? AND role = 'OWNER'
                ORDER BY id ASC
                LIMIT 1
                """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, businessId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (SQLException e) {
            throw new AppException("Unable to load business owner account.", e);
        }
    }

    private User mapRow(ResultSet rs) throws SQLException {
        User u = new User();
        u.setId(rs.getLong("id"));
        u.setBusinessId(rs.getLong("business_id"));
        u.setFullName(rs.getString("full_name"));
        u.setEmail(rs.getString("email"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setMobile(rs.getString("mobile"));
        u.setRole(rs.getString("role"));
        u.setStatus(rs.getString("status"));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) {
            u.setCreatedAt(ts.toLocalDateTime());
        }
        return u;
    }
}
