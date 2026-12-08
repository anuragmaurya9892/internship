package com.msmepulse.dao;

import com.msmepulse.exception.AppException;
import com.msmepulse.model.BusinessThreadSummary;
import com.msmepulse.model.Message;
import com.msmepulse.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class MessageDAO {

    public long insert(Message message) {
        boolean hasCustomTime = message.getCreatedAt() != null;
        String sql = hasCustomTime
                ? """
                  INSERT INTO messages
                    (business_id, sender_user_id, sender_role, recipient_email, subject, body,
                     email_status, email_error, internet_message_id, is_read, created_at)
                  VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                  """
                : """
                  INSERT INTO messages
                    (business_id, sender_user_id, sender_role, recipient_email, subject, body,
                     email_status, email_error, internet_message_id, is_read)
                  VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                  """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, message.getBusinessId());
            ps.setLong(2, message.getSenderUserId());
            ps.setString(3, message.getSenderRole());
            ps.setString(4, message.getRecipientEmail());
            ps.setString(5, truncate(message.getSubject(), 180));
            ps.setString(6, message.getBody());
            ps.setString(7, message.getEmailStatus());
            if (message.getEmailError() != null && !message.getEmailError().isBlank()) {
                ps.setString(8, truncate(message.getEmailError(), 255));
            } else {
                ps.setNull(8, Types.VARCHAR);
            }
            if (message.getInternetMessageId() != null && !message.getInternetMessageId().isBlank()) {
                ps.setString(9, truncate(message.getInternetMessageId().trim(), 255));
            } else {
                ps.setNull(9, Types.VARCHAR);
            }
            ps.setBoolean(10, message.isRead());
            if (hasCustomTime) {
                ps.setTimestamp(11, Timestamp.valueOf(message.getCreatedAt()));
            }
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    long id = rs.getLong(1);
                    message.setId(id);
                    return id;
                }
            }
            throw new SQLException("Inserting message failed, no ID obtained.");
        } catch (SQLException e) {
            throw new AppException("Unable to save message.", e);
        }
    }

    public boolean existsByInternetMessageId(String internetMessageId) {
        if (internetMessageId == null || internetMessageId.isBlank()) {
            return false;
        }
        String sql = "SELECT 1 FROM messages WHERE internet_message_id = ? LIMIT 1";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, truncate(internetMessageId.trim(), 255));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new AppException("Unable to check message deduplication.", e);
        }
    }

    public Message findByInternetMessageId(String internetMessageId) {
        if (internetMessageId == null || internetMessageId.isBlank()) {
            return null;
        }
        String sql = """
                SELECT m.id, m.business_id, b.name AS business_name,
                       m.sender_user_id, u.full_name AS sender_name, u.email AS sender_email,
                       m.sender_role, m.recipient_email, m.subject, m.body,
                       m.email_status, m.email_error, m.internet_message_id, m.is_read, m.created_at
                FROM messages m
                JOIN businesses b ON b.id = m.business_id
                JOIN users u ON u.id = m.sender_user_id
                WHERE m.internet_message_id = ?
                LIMIT 1
                """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, truncate(internetMessageId.trim(), 255));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (SQLException e) {
            throw new AppException("Unable to find message by Message-ID.", e);
        }
    }

    public Message findById(long messageId) {
        String sql = """
                SELECT m.id, m.business_id, b.name AS business_name,
                       m.sender_user_id, u.full_name AS sender_name, u.email AS sender_email,
                       m.sender_role, m.recipient_email, m.subject, m.body,
                       m.email_status, m.email_error, m.internet_message_id, m.is_read, m.created_at
                FROM messages m
                JOIN businesses b ON b.id = m.business_id
                JOIN users u ON u.id = m.sender_user_id
                WHERE m.id = ?
                """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, messageId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (SQLException e) {
            throw new AppException("Unable to load message.", e);
        }
    }

    public Message findByIdAndBusiness(long messageId, long businessId) {
        String sql = """
                SELECT m.id, m.business_id, b.name AS business_name,
                       m.sender_user_id, u.full_name AS sender_name, u.email AS sender_email,
                       m.sender_role, m.recipient_email, m.subject, m.body,
                       m.email_status, m.email_error, m.internet_message_id, m.is_read, m.created_at
                FROM messages m
                JOIN businesses b ON b.id = m.business_id
                JOIN users u ON u.id = m.sender_user_id
                WHERE m.id = ? AND m.business_id = ?
                """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, messageId);
            ps.setLong(2, businessId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (SQLException e) {
            throw new AppException("Unable to load message.", e);
        }
    }

    public List<Message> listByBusiness(long businessId) {
        String sql = """
                SELECT m.id, m.business_id, b.name AS business_name,
                       m.sender_user_id, u.full_name AS sender_name, u.email AS sender_email,
                       m.sender_role, m.recipient_email, m.subject, m.body,
                       m.email_status, m.email_error, m.internet_message_id, m.is_read, m.created_at
                FROM messages m
                JOIN businesses b ON b.id = m.business_id
                JOIN users u ON u.id = m.sender_user_id
                WHERE m.business_id = ?
                ORDER BY m.created_at DESC, m.id DESC
                """;
        List<Message> results = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, businessId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
            }
            return results;
        } catch (SQLException e) {
            throw new AppException("Unable to load conversation messages.", e);
        }
    }

    public List<Message> listAll(Long businessIdFilter) {
        StringBuilder sql = new StringBuilder("""
                SELECT m.id, m.business_id, b.name AS business_name,
                       m.sender_user_id, u.full_name AS sender_name, u.email AS sender_email,
                       m.sender_role, m.recipient_email, m.subject, m.body,
                       m.email_status, m.email_error, m.internet_message_id, m.is_read, m.created_at
                FROM messages m
                JOIN businesses b ON b.id = m.business_id
                JOIN users u ON u.id = m.sender_user_id
                WHERE 1 = 1
                """);
        if (businessIdFilter != null) {
            sql.append(" AND m.business_id = ? ");
        }
        sql.append(" ORDER BY m.created_at DESC, m.id DESC ");

        List<Message> results = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            if (businessIdFilter != null) {
                ps.setLong(1, businessIdFilter);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
            }
            return results;
        } catch (SQLException e) {
            throw new AppException("Unable to load messages.", e);
        }
    }

    public List<BusinessThreadSummary> listThreadSummaries() {
        String sql = """
                SELECT b.id AS business_id,
                       b.name AS business_name,
                       b.status AS business_status,
                       (SELECT u.full_name FROM users u WHERE u.business_id = b.id AND u.role = 'OWNER' ORDER BY u.id LIMIT 1) AS owner_name,
                       (SELECT u.email FROM users u WHERE u.business_id = b.id AND u.role = 'OWNER' ORDER BY u.id LIMIT 1) AS owner_email,
                       COUNT(m.id) AS total_messages,
                       COALESCE(SUM(CASE WHEN m.sender_role = 'OWNER' AND m.is_read = FALSE THEN 1 ELSE 0 END), 0) AS unread_from_owner,
                       MAX(m.created_at) AS last_message_at
                FROM businesses b
                LEFT JOIN messages m ON m.business_id = b.id
                WHERE NOT EXISTS (
                    SELECT 1 FROM users u WHERE u.business_id = b.id AND u.role = 'ADMIN'
                )
                GROUP BY b.id, b.name, b.status
                ORDER BY unread_from_owner DESC, last_message_at DESC, b.name ASC
                """;
        List<BusinessThreadSummary> results = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                BusinessThreadSummary summary = new BusinessThreadSummary();
                summary.setBusinessId(rs.getLong("business_id"));
                summary.setBusinessName(rs.getString("business_name"));
                summary.setBusinessStatus(rs.getString("business_status"));
                summary.setOwnerName(rs.getString("owner_name"));
                summary.setOwnerEmail(rs.getString("owner_email"));
                summary.setTotalMessages(rs.getInt("total_messages"));
                summary.setUnreadFromOwner(rs.getInt("unread_from_owner"));
                Timestamp ts = rs.getTimestamp("last_message_at");
                if (ts != null) {
                    summary.setLastMessageAt(ts.toLocalDateTime());
                }
                results.add(summary);
            }
            return results;
        } catch (SQLException e) {
            throw new AppException("Unable to load business message threads.", e);
        }
    }

    public int markReadByBusinessAndSenderRole(long businessId, String senderRole) {
        String sql = "UPDATE messages SET is_read = TRUE WHERE business_id = ? AND sender_role = ? AND is_read = FALSE";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, businessId);
            ps.setString(2, senderRole);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new AppException("Unable to mark messages as read.", e);
        }
    }

    public int countUnreadForOwner(long businessId) {
        String sql = "SELECT COUNT(*) FROM messages WHERE business_id = ? AND sender_role = 'ADMIN' AND is_read = FALSE";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, businessId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new AppException("Unable to count unread messages.", e);
        }
    }

    public int countTotalUnreadForAdmin() {
        String sql = "SELECT COUNT(*) FROM messages WHERE sender_role = 'OWNER' AND is_read = FALSE";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new AppException("Unable to count unread messages.", e);
        }
    }

    public boolean updateEmailDelivery(long messageId, String emailStatus, String emailError, String internetMessageId) {
        String sql = "UPDATE messages SET email_status = ?, email_error = ?, internet_message_id = COALESCE(?, internet_message_id) WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, emailStatus);
            if (emailError != null && !emailError.isBlank()) {
                ps.setString(2, truncate(emailError, 255));
            } else {
                ps.setNull(2, Types.VARCHAR);
            }
            if (internetMessageId != null && !internetMessageId.isBlank()) {
                ps.setString(3, truncate(internetMessageId.trim(), 255));
            } else {
                ps.setNull(3, Types.VARCHAR);
            }
            ps.setLong(4, messageId);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new AppException("Unable to update email delivery status.", e);
        }
    }

    private Message mapRow(ResultSet rs) throws SQLException {
        Message m = new Message();
        m.setId(rs.getLong("id"));
        m.setBusinessId(rs.getLong("business_id"));
        m.setBusinessName(rs.getString("business_name"));
        m.setSenderUserId(rs.getLong("sender_user_id"));
        m.setSenderName(rs.getString("sender_name"));
        m.setSenderEmail(rs.getString("sender_email"));
        m.setSenderRole(rs.getString("sender_role"));
        m.setRecipientEmail(rs.getString("recipient_email"));
        m.setSubject(rs.getString("subject"));
        m.setBody(rs.getString("body"));
        m.setEmailStatus(rs.getString("email_status"));
        m.setEmailError(rs.getString("email_error"));
        m.setInternetMessageId(rs.getString("internet_message_id"));
        m.setRead(rs.getBoolean("is_read"));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) {
            m.setCreatedAt(ts.toLocalDateTime());
        }
        return m;
    }

    private static String truncate(String value, int maxLen) {
        if (value == null) return null;
        return value.length() <= maxLen ? value : value.substring(0, maxLen);
    }
}
