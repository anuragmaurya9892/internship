package com.college.servlet;

import com.college.dao.PasswordResetDAO;
import com.college.util.DataAccessException;
import com.college.util.PasswordUtil;
import com.college.util.RegistrationException;
import com.college.util.ValidationUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Validates one-time password reset tokens and atomically updates the user's password.
 */
public class ResetPasswordServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final Pattern TOKEN_HEX_PATTERN = Pattern.compile("^[0-9a-fA-F]{64}$");

    private transient PasswordResetDAO passwordResetDAO;

    @Override
    public void init() {
        this.passwordResetDAO = new PasswordResetDAO();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        String token = ValidationUtil.trim(req.getParameter("token"));
        if (!isValidTokenFormat(token)) {
            req.setAttribute("tokenValid", false);
            req.setAttribute("error", "This password reset link is invalid or incomplete. Please request a new one.");
            req.getRequestDispatcher("/reset-password.jsp").forward(req, resp);
            return;
        }

        try {
            Optional<String> emailOpt = passwordResetDAO.findValidTokenEmail(PasswordUtil.sha256Hex(token));
            if (emailOpt.isEmpty()) {
                req.setAttribute("tokenValid", false);
                req.setAttribute("error",
                        "This password reset link has expired or has already been used. Please request a new reset link.");
            } else {
                req.setAttribute("tokenValid", true);
                req.setAttribute("token", token);
                req.setAttribute("maskedEmail", maskEmail(emailOpt.get()));
            }
            req.getRequestDispatcher("/reset-password.jsp").forward(req, resp);
        } catch (DataAccessException e) {
            log("Database error validating reset token", e);
            req.setAttribute("tokenValid", false);
            req.setAttribute("error", "Could not verify your reset link right now. Please try again shortly.");
            req.getRequestDispatcher("/reset-password.jsp").forward(req, resp);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        String token = ValidationUtil.trim(req.getParameter("token"));
        String password = req.getParameter("password");
        String confirmPassword = req.getParameter("confirmPassword");

        if (!isValidTokenFormat(token)) {
            req.setAttribute("tokenValid", false);
            req.setAttribute("error", "This password reset link is invalid. Please request a new one.");
            req.getRequestDispatcher("/reset-password.jsp").forward(req, resp);
            return;
        }

        List<String> errors = new ArrayList<>();
        if (!ValidationUtil.isValidPassword(password)) {
            errors.add("Password must be 8–64 characters and include uppercase, lowercase, a digit, and a special character.");
        }
        if (confirmPassword == null || !confirmPassword.equals(password)) {
            errors.add("Confirm password must match the new password.");
        }

        String tokenHash = PasswordUtil.sha256Hex(token);

        if (!errors.isEmpty()) {
            try {
                Optional<String> emailOpt = passwordResetDAO.findValidTokenEmail(tokenHash);
                if (emailOpt.isEmpty()) {
                    req.setAttribute("tokenValid", false);
                    req.setAttribute("error",
                            "This password reset link has expired or has already been used. Please request a new one.");
                } else {
                    req.setAttribute("tokenValid", true);
                    req.setAttribute("token", token);
                    req.setAttribute("maskedEmail", maskEmail(emailOpt.get()));
                    req.setAttribute("errors", errors);
                }
            } catch (DataAccessException e) {
                log("Database error re-checking token", e);
                req.setAttribute("tokenValid", false);
                req.setAttribute("error", "A database error occurred. Please try again.");
            }
            req.getRequestDispatcher("/reset-password.jsp").forward(req, resp);
            return;
        }

        try {
            String newPasswordHash = PasswordUtil.hashPassword(password);
            passwordResetDAO.resetPasswordWithToken(tokenHash, newPasswordHash);

            HttpSession existing = req.getSession(false);
            if (existing != null) {
                existing.invalidate();
            }
            HttpSession fresh = req.getSession(true);
            fresh.setAttribute("flashSuccess",
                    "Your password has been reset successfully. Please sign in with your new password.");
            resp.sendRedirect(req.getContextPath() + "/login");

        } catch (RegistrationException e) {
            req.setAttribute("tokenValid", false);
            req.setAttribute("error", e.getMessage());
            req.getRequestDispatcher("/reset-password.jsp").forward(req, resp);
        } catch (DataAccessException e) {
            log("Database error while resetting password", e);
            req.setAttribute("tokenValid", true);
            req.setAttribute("token", token);
            req.setAttribute("errors", List.of("Unable to update your password due to a database error. Please try again."));
            req.getRequestDispatcher("/reset-password.jsp").forward(req, resp);
        }
    }

    private boolean isValidTokenFormat(String token) {
        return token != null && TOKEN_HEX_PATTERN.matcher(token).matches();
    }

    private String maskEmail(String email) {
        if (email == null || !email.contains("@")) {
            return "";
        }
        String[] parts = email.split("@", 2);
        String local = parts[0];
        if (local.length() <= 2) {
            return local.charAt(0) + "***@" + parts[1];
        }
        return local.substring(0, 2) + "***@" + parts[1];
    }
}
