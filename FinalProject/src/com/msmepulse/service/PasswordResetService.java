package com.msmepulse.service;

import com.msmepulse.dao.BusinessDAO;
import com.msmepulse.dao.PasswordResetDAO;
import com.msmepulse.dao.UserDAO;
import com.msmepulse.exception.AppException;
import com.msmepulse.exception.ValidationException;
import com.msmepulse.model.Business;
import com.msmepulse.model.User;
import com.msmepulse.util.DBConnection;
import com.msmepulse.util.DateUtil;
import com.msmepulse.util.PasswordUtil;
import com.msmepulse.util.ValidationUtil;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Handles secure password reset token issuance (SHA-256 hashed, 15-minute TTL, single-use)
 * and email delivery via SmtpMailService.
 */
public class PasswordResetService {
    public static final int TOKEN_TTL_MINUTES = 15;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserDAO userDAO = new UserDAO();
    private final BusinessDAO businessDAO = new BusinessDAO();
    private final PasswordResetDAO resetDAO = new PasswordResetDAO();
    private final SmtpMailService smtpMailService = new SmtpMailService();

    public record ResetRequestResult(boolean tokenIssued, String rawToken, SmtpMailService.DeliveryResult delivery) {}

    public ResetRequestResult requestPasswordReset(String email, String appBaseUrl) {
        String cleanEmail = ValidationUtil.trimToNull(email);
        if (!ValidationUtil.isValidEmail(cleanEmail)) {
            throw new ValidationException("Please enter a valid email address.",
                    Map.of("email", "Enter a valid registered email address."));
        }

        User user = userDAO.findByEmail(cleanEmail);
        if (user == null || !"ACTIVE".equalsIgnoreCase(user.getStatus())) {
            // Do not disclose whether the email exists (prevents account enumeration)
            return new ResetRequestResult(false, null, null);
        }
        Business business = businessDAO.findById(user.getBusinessId());
        if (business == null || !"ACTIVE".equalsIgnoreCase(business.getStatus())) {
            return new ResetRequestResult(false, null, null);
        }

        String rawToken = generateRawToken();
        String tokenHash = sha256Hex(rawToken);
        LocalDateTime expiresAt = DateUtil.now().plusMinutes(TOKEN_TTL_MINUTES);

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);
            resetDAO.invalidateUnusedForUser(conn, user.getId());
            resetDAO.create(conn, user.getId(), tokenHash, expiresAt);
            conn.commit();
        } catch (SQLException e) {
            DBConnection.rollbackQuietly(conn);
            throw new AppException("Unable to process password reset request right now.", e);
        } finally {
            DBConnection.restoreAutoCommitAndClose(conn);
        }

        String base = appBaseUrl == null ? "" : appBaseUrl.replaceAll("/+$", "");
        String resetLink = base + "/reset-password?token=" + rawToken;
        String emailBody = """
                Hello %s,

                We received a request to reset the password for your MSME Pulse account (%s).

                Click the link below to choose a new password (valid for %d minutes, single-use):
                %s

                If you did not request a password reset, you can safely ignore this email — your password will remain unchanged.

                — MSME Pulse Security
                """.formatted(user.getFullName(), user.getEmail(), TOKEN_TTL_MINUTES, resetLink);

        SmtpMailService.DeliveryResult delivery = smtpMailService.sendEmail(
                user.getEmail(),
                null,
                null,
                "[MSME Pulse] Reset Your Password",
                emailBody
        );

        return new ResetRequestResult(true, rawToken, delivery);
    }

    public User validateResetToken(String rawToken) {
        String cleanToken = ValidationUtil.trimToNull(rawToken);
        if (cleanToken == null || cleanToken.length() < 20) {
            return null;
        }
        PasswordResetDAO.ResetTokenRecord record = resetDAO.findByTokenHash(sha256Hex(cleanToken));
        if (record == null || record.usedAt() != null
                || record.expiresAt() == null || !record.expiresAt().isAfter(DateUtil.now())) {
            return null;
        }
        User user = userDAO.findById(record.userId());
        if (user == null || !"ACTIVE".equalsIgnoreCase(user.getStatus())) {
            return null;
        }
        Business business = businessDAO.findById(user.getBusinessId());
        if (business == null || !"ACTIVE".equalsIgnoreCase(business.getStatus())) {
            return null;
        }
        return user;
    }

    public void resetPassword(String rawToken, String newPassword, String confirmPassword) {
        String cleanToken = ValidationUtil.trimToNull(rawToken);
        if (cleanToken == null || cleanToken.length() < 20) {
            throw new ValidationException("This password reset link is invalid or has expired. Please request a new one.");
        }

        Map<String, String> fieldErrors = new LinkedHashMap<>();
        if (!ValidationUtil.isValidPassword(newPassword)) {
            fieldErrors.put("password", "Password must be at least 8 characters and contain both letters and numbers.");
        }
        if (confirmPassword == null || !confirmPassword.equals(newPassword)) {
            fieldErrors.put("confirmPassword", "Passwords do not match.");
        }
        if (!fieldErrors.isEmpty()) {
            throw new ValidationException("Please correct the highlighted password fields.", fieldErrors);
        }

        String tokenHash = sha256Hex(cleanToken);
        User updatedUser;
        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            PasswordResetDAO.ResetTokenRecord record = resetDAO.findByTokenHashForUpdate(conn, tokenHash);
            if (record == null || record.usedAt() != null
                    || record.expiresAt() == null || !record.expiresAt().isAfter(DateUtil.now())) {
                throw new ValidationException("This password reset link is invalid or has expired. Please request a new one.");
            }

            User user = userDAO.findById(record.userId());
            Business business = user != null ? businessDAO.findById(user.getBusinessId()) : null;
            if (user == null || !"ACTIVE".equalsIgnoreCase(user.getStatus())
                    || business == null || !"ACTIVE".equalsIgnoreCase(business.getStatus())) {
                throw new ValidationException("This account is currently inactive or suspended.");
            }

            String newHash = PasswordUtil.hashPassword(newPassword);
            if (!userDAO.updatePasswordHash(conn, user.getId(), newHash)) {
                throw new AppException("Unable to update password.");
            }
            if (!resetDAO.markUsed(conn, record.id())) {
                throw new ValidationException("This password reset link has already been used.");
            }

            conn.commit();
            updatedUser = user;
        } catch (ValidationException e) {
            DBConnection.rollbackQuietly(conn);
            throw e;
        } catch (SQLException e) {
            DBConnection.rollbackQuietly(conn);
            throw new AppException("Unable to reset password right now. Please try again.", e);
        } finally {
            DBConnection.restoreAutoCommitAndClose(conn);
        }

        // Send confirmation email outside DB transaction
        String confirmBody = """
                Hello %s,

                Your MSME Pulse account password (%s) was successfully changed on %s.

                If you did not perform this change, please contact the Platform Administrator immediately.

                — MSME Pulse Security
                """.formatted(updatedUser.getFullName(), updatedUser.getEmail(), DateUtil.formatDateTime(DateUtil.now()));

        smtpMailService.sendEmail(
                updatedUser.getEmail(),
                null,
                null,
                "[MSME Pulse] Your Password Was Changed",
                confirmBody
        );
    }

    public static String generateRawToken() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public static String sha256Hex(String value) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new AppException("SHA-256 algorithm unavailable.", e);
        }
    }
}
