package com.college.servlet;

import com.college.dao.PasswordResetDAO;
import com.college.dao.StudentDAO;
import com.college.model.Student;
import com.college.util.DataAccessException;
import com.college.util.EmailUtil;
import com.college.util.PasswordUtil;
import com.college.util.ValidationUtil;
import jakarta.mail.MessagingException;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

/**
 * Handles password reset requests by generating an expiring single-use token, storing only its
 * SHA-256 hash in MySQL, and delivering a reset link via Jakarta Mail SMTP.
 */
public class ForgotPasswordServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final int TOKEN_EXPIRY_MINUTES = 15;

    private transient StudentDAO studentDAO;
    private transient PasswordResetDAO passwordResetDAO;

    @Override
    public void init() {
        this.studentDAO = new StudentDAO();
        this.passwordResetDAO = new PasswordResetDAO();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (session != null && session.getAttribute("loggedUser") != null) {
            Student user = (Student) session.getAttribute("loggedUser");
            resp.sendRedirect(req.getContextPath() + (user.isAdmin() ? "/admin/dashboard" : "/courses"));
            return;
        }
        req.setAttribute("smtpConfigured", EmailUtil.isSmtpConfigured());
        req.getRequestDispatcher("/forgot-password.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        String email = ValidationUtil.trim(req.getParameter("email")).toLowerCase();
        req.setAttribute("smtpConfigured", EmailUtil.isSmtpConfigured());

        if (!ValidationUtil.isValidEmail(email)) {
            req.setAttribute("error", "Please enter a valid college email address.");
            req.setAttribute("formEmail", email);
            req.getRequestDispatcher("/forgot-password.jsp").forward(req, resp);
            return;
        }

        boolean smtpConfigured = EmailUtil.isSmtpConfigured();
        if (!smtpConfigured && !EmailUtil.isDevFallbackEnabled()) {
            req.setAttribute("error",
                    "Email delivery is not configured on this server. Please configure SMTP settings in mail.properties.");
            req.setAttribute("formEmail", email);
            req.getRequestDispatcher("/forgot-password.jsp").forward(req, resp);
            return;
        }

        String tokenHash = null;
        try {
            Optional<Student> userOpt = studentDAO.findByEmail(email);
            HttpSession session = req.getSession(true);

            if (userOpt.isPresent()) {
                Student user = userOpt.get();
                String rawToken = PasswordUtil.generateResetToken();
                tokenHash = PasswordUtil.sha256Hex(rawToken);

                passwordResetDAO.createToken(user.getId(), tokenHash, TOKEN_EXPIRY_MINUTES);

                String baseUrl = EmailUtil.resolveBaseUrl(buildRequestBaseUrl(req));
                String resetLink = baseUrl + "/reset-password?token="
                        + URLEncoder.encode(rawToken, StandardCharsets.UTF_8);

                if (smtpConfigured) {
                    EmailUtil.sendPasswordResetEmail(
                            user.getEmail(), user.getName(), resetLink, TOKEN_EXPIRY_MINUTES);
                } else {
                    log("[DEV MODE - SMTP not configured] Password reset link for " + user.getEmail() + ": " + resetLink);
                    session.setAttribute("devResetLink", resetLink);
                    session.setAttribute("devResetEmail", user.getEmail());
                }
            }

            // Generic confirmation prevents revealing whether an email is registered
            session.setAttribute("flashSuccess",
                    "If an account exists for " + email
                            + ", a password reset link has been sent. The link expires in "
                            + TOKEN_EXPIRY_MINUTES + " minutes.");
            resp.sendRedirect(req.getContextPath() + "/forgot-password");

        } catch (MessagingException e) {
            if (tokenHash != null) {
                passwordResetDAO.deleteByTokenHash(tokenHash);
            }
            log("Failed to send password reset email via SMTP", e);
            req.setAttribute("error",
                    "Could not send the reset email via SMTP (" + e.getMessage()
                            + "). Please verify your mail.properties or MAIL_* environment settings.");
            req.setAttribute("formEmail", email);
            req.getRequestDispatcher("/forgot-password.jsp").forward(req, resp);
        } catch (DataAccessException e) {
            log("Database error during forgot-password request", e);
            req.setAttribute("error", "A database error occurred while processing your request. Please try again.");
            req.setAttribute("formEmail", email);
            req.getRequestDispatcher("/forgot-password.jsp").forward(req, resp);
        }
    }

    private String buildRequestBaseUrl(HttpServletRequest req) {
        String scheme = req.getScheme();
        String host = req.getServerName();
        int port = req.getServerPort();
        boolean isDefaultPort = ("http".equalsIgnoreCase(scheme) && port == 80)
                || ("https".equalsIgnoreCase(scheme) && port == 443);

        StringBuilder sb = new StringBuilder();
        sb.append(scheme).append("://").append(host);
        if (!isDefaultPort) {
            sb.append(':').append(port);
        }
        sb.append(req.getContextPath());
        return sb.toString();
    }
}
