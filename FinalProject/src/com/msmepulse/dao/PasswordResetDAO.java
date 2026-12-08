package com.msmepulse.dao;

import com.msmepulse.exception.AppException;
import com.msmepulse.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;

public class PasswordResetDAO {

    public record ResetTokenRecord(long id, long userId, String tokenHash,
                                   LocalDateTime expiresAt, LocalDateTime usedAt) {}

    public void invalidateUnusedForUser(Connection conn, long userId) throws SQLException {
        String sql = "UPDATE password_reset_tokens SET used_at = CURRENT_TIMESTAMP WHERE user_id = ? AND used_at IS NULL";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.executeUpdate();
        }
    }

    public long create(Connection conn, long userId, String tokenHash, LocalDateTime expiresAt) throws SQLException {
        String sql = """
                INSERT INTO password_reset_tokens (user_id, token_hash, expires_at)
                VALUES (?, ?, ?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, userId);
            ps.setString(2, tokenHash);
            ps.setTimestamp(3, Timestamp.valueOf(expiresAt));
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getLong(1);
                }
            }
            throw new SQLException("Creating password reset token failed, no ID obtained.");
        }
    }

    public ResetTokenRecord findByTokenHash(String tokenHash) {
        String sql = """
                SELECT id, user_id, token_hash, expires_at, used_at
                FROM password_reset_tokens
                WHERE token_hash = ?
                LIMIT 1
                """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tokenHash);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (SQLException e) {
            throw new AppException("Unable to verify password reset token.", e);
        }
    }

    public ResetTokenRecord findByTokenHashForUpdate(Connection conn, String tokenHash) throws SQLException {
        String sql = """
                SELECT id, user_id, token_hash, expires_at, used_at
                FROM password_reset_tokens
                WHERE token_hash = ?
                FOR UPDATE
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tokenHash);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    public boolean markUsed(Connection conn, long tokenId) throws SQLException {
        String sql = "UPDATE password_reset_tokens SET used_at = CURRENT_TIMESTAMP WHERE id = ? AND used_at IS NULL";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, tokenId);
            return ps.executeUpdate() == 1;
        }
    }

    private ResetTokenRecord mapRow(ResultSet rs) throws SQLException {
        Timestamp expTs = rs.getTimestamp("expires_at");
        Timestamp usedTs = rs.getTimestamp("used_at");
        return new ResetTokenRecord(
                rs.getLong("id"),
                rs.getLong("user_id"),
                rs.getString("token_hash"),
                expTs != null ? expTs.toLocalDateTime() : null,
                usedTs != null ? usedTs.toLocalDateTime() : null
        );
    }
}
