package com.college.dao;

import com.college.util.DBConnection;
import com.college.util.DataAccessException;
import com.college.util.RegistrationException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

/**
 * DAO for {@code password_reset_tokens} managing single-use, expiring password reset tokens
 * with atomic JDBC transactions.
 */
public class PasswordResetDAO {

    /**
     * Invalidates any prior unused reset tokens for the student and stores a new SHA-256 token hash
     * with an expiry offset calculated using the database clock ({@code CURRENT_TIMESTAMP}).
     */
    public void createToken(int studentId, String tokenHash, int expiryMinutes) {
        String invalidateOldSql = "UPDATE password_reset_tokens SET used = TRUE "
                + "WHERE student_id = ? AND used = FALSE";
        String insertSql = "INSERT INTO password_reset_tokens (student_id, token_hash, expires_at) "
                + "VALUES (?, ?, TIMESTAMPADD(MINUTE, ?, CURRENT_TIMESTAMP))";

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement invPs = conn.prepareStatement(invalidateOldSql)) {
                    invPs.setInt(1, studentId);
                    invPs.executeUpdate();
                }

                try (PreparedStatement insPs = conn.prepareStatement(insertSql)) {
                    insPs.setInt(1, studentId);
                    insPs.setString(2, tokenHash);
                    insPs.setInt(3, expiryMinutes);
                    insPs.executeUpdate();
                }

                conn.commit();
            } catch (SQLException e) {
                rollbackQuietly(conn);
                throw new DataAccessException("Failed to create password reset token", e);
            } finally {
                restoreAutoCommit(conn);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not connect to database while creating reset token", e);
        }
    }

    /**
     * Checks whether a token hash corresponds to an unused, unexpired reset record
     * and returns the associated student's email if valid.
     */
    public Optional<String> findValidTokenEmail(String tokenHash) {
        String sql = "SELECT s.email "
                + "FROM password_reset_tokens t "
                + "JOIN students s ON t.student_id = s.id "
                + "WHERE t.token_hash = ? AND t.used = FALSE AND t.expires_at > CURRENT_TIMESTAMP";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tokenHash);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(rs.getString("email"));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new DataAccessException("Failed to validate password reset token", e);
        }
    }

    /**
     * Atomically verifies and consumes a reset token while updating the user's password hash.
     * Uses {@code SELECT ... FOR UPDATE} so a token can never be replayed concurrently.
     *
     * @throws RegistrationException if the token does not exist, has already been used, or has expired
     */
    public void resetPasswordWithToken(String tokenHash, String newPasswordHash) throws RegistrationException {
        String lockTokenSql = "SELECT id, student_id, used, (expires_at > CURRENT_TIMESTAMP) AS not_expired "
                + "FROM password_reset_tokens WHERE token_hash = ? FOR UPDATE";
        String updatePasswordSql = "UPDATE students SET password = ? WHERE id = ?";
        String markUsedSql = "UPDATE password_reset_tokens SET used = TRUE WHERE student_id = ? AND used = FALSE";

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int studentId;
                try (PreparedStatement lockPs = conn.prepareStatement(lockTokenSql)) {
                    lockPs.setString(1, tokenHash);
                    try (ResultSet rs = lockPs.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            throw new RegistrationException(
                                    "This password reset link is invalid. Please request a new reset link.");
                        }
                        boolean used = rs.getBoolean("used");
                        boolean notExpired = rs.getInt("not_expired") == 1;
                        if (used || !notExpired) {
                            conn.rollback();
                            throw new RegistrationException(
                                    "This password reset link has expired or has already been used. Please request a new one.");
                        }
                        studentId = rs.getInt("student_id");
                    }
                }

                try (PreparedStatement pwdPs = conn.prepareStatement(updatePasswordSql)) {
                    pwdPs.setString(1, newPasswordHash);
                    pwdPs.setInt(2, studentId);
                    int updated = pwdPs.executeUpdate();
                    if (updated != 1) {
                        conn.rollback();
                        throw new RegistrationException("Account could not be updated.");
                    }
                }

                try (PreparedStatement usedPs = conn.prepareStatement(markUsedSql)) {
                    usedPs.setInt(1, studentId);
                    usedPs.executeUpdate();
                }

                conn.commit();
            } catch (RegistrationException e) {
                throw e;
            } catch (SQLException e) {
                rollbackQuietly(conn);
                throw new DataAccessException("Transaction failed while resetting password", e);
            } finally {
                restoreAutoCommit(conn);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not connect to database while resetting password", e);
        }
    }

    /**
     * Deletes a reset token if email delivery fails so no dangling unused token remains.
     */
    public void deleteByTokenHash(String tokenHash) {
        String sql = "DELETE FROM password_reset_tokens WHERE token_hash = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tokenHash);
            ps.executeUpdate();
        } catch (SQLException ignored) {
            // Best-effort cleanup
        }
    }

    private void rollbackQuietly(Connection conn) {
        try {
            conn.rollback();
        } catch (SQLException ignored) {
            // Preserve original exception
        }
    }

    private void restoreAutoCommit(Connection conn) {
        try {
            conn.setAutoCommit(true);
        } catch (SQLException ignored) {
            // Connection closes via try-with-resources
        }
    }
}
