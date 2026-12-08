package com.msmepulse.servlet;

import com.msmepulse.exception.DuplicateRecordException;
import com.msmepulse.exception.ValidationException;
import com.msmepulse.model.User;
import com.msmepulse.service.AuthService;
import com.msmepulse.service.PasswordResetService;
import com.msmepulse.util.CsrfUtil;
import com.msmepulse.util.ValidationUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.Map;

public class AuthServlet extends BaseServlet {
    private static final long serialVersionUID = 1L;
    private final transient AuthService authService = new AuthService();
    private final transient PasswordResetService passwordResetService = new PasswordResetService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String servletPath = req.getServletPath();
        HttpSession existing = req.getSession(false);

        if ("/login".equals(servletPath)) {
            if (existing != null && existing.getAttribute("userId") != null) {
                String role = String.valueOf(existing.getAttribute("role"));
                redirect(req, resp, "ADMIN".equalsIgnoreCase(role) ? "/admin/businesses" : "/dashboard");
                return;
            }
            if ("1".equals(req.getParameter("suspended"))) {
                req.setAttribute("errorMessage", "Your session ended because the account is suspended or inactive.");
            }
            if ("1".equals(req.getParameter("loggedOut"))) {
                req.setAttribute("successMessage", "You have been signed out safely.");
            }
            forward(req, resp, "auth/login.jsp");
            return;
        }

        if ("/register".equals(servletPath)) {
            if (existing != null && existing.getAttribute("userId") != null) {
                redirect(req, resp, "/dashboard");
                return;
            }
            forward(req, resp, "auth/register.jsp");
            return;
        }

        if ("/forgot-password".equals(servletPath)) {
            forward(req, resp, "auth/forgot-password.jsp");
            return;
        }

        if ("/reset-password".equals(servletPath)) {
            String token = ValidationUtil.trimToEmpty(req.getParameter("token"));
            User user = passwordResetService.validateResetToken(token);
            req.setAttribute("token", token);
            req.setAttribute("tokenValid", user != null);
            if (user != null) {
                req.setAttribute("resetEmail", user.getEmail());
            }
            forward(req, resp, "auth/reset-password.jsp");
            return;
        }

        resp.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String servletPath = req.getServletPath();

        if ("/login".equals(servletPath)) {
            handleLogin(req, resp);
        } else if ("/register".equals(servletPath)) {
            handleRegister(req, resp);
        } else if ("/forgot-password".equals(servletPath)) {
            handleForgotPassword(req, resp);
        } else if ("/reset-password".equals(servletPath)) {
            handleResetPassword(req, resp);
        } else if ("/logout".equals(servletPath)) {
            handleLogout(req, resp);
        } else {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    private void handleLogin(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String email = ValidationUtil.trimToEmpty(req.getParameter("email"));
        String password = req.getParameter("password");

        try {
            AuthService.AuthResult result = authService.authenticate(email, password);
            HttpSession session = req.getSession(true);
            req.changeSessionId(); // Rotate session ID on login to prevent session fixation

            User user = result.user();
            session.setAttribute("userId", user.getId());
            session.setAttribute("businessId", user.getBusinessId());
            session.setAttribute("role", user.getRole());
            session.setAttribute("displayName", user.getFullName());
            session.setAttribute("businessName", result.business().getName());
            CsrfUtil.rotateToken(session);

            if ("ADMIN".equalsIgnoreCase(user.getRole())) {
                redirect(req, resp, "/admin/businesses");
            } else {
                redirect(req, resp, "/dashboard");
            }
        } catch (ValidationException e) {
            req.setAttribute("errorMessage", e.getMessage());
            req.setAttribute("email", email);
            forward(req, resp, "auth/login.jsp");
        }
    }

    private void handleRegister(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String businessName = ValidationUtil.trimToEmpty(req.getParameter("businessName"));
        String businessType = ValidationUtil.trimToEmpty(req.getParameter("businessType"));
        String ownerName = ValidationUtil.trimToEmpty(req.getParameter("ownerName"));
        String email = ValidationUtil.trimToEmpty(req.getParameter("email"));
        String mobile = ValidationUtil.trimToEmpty(req.getParameter("mobile"));
        String address = ValidationUtil.trimToEmpty(req.getParameter("address"));
        String password = req.getParameter("password");
        String confirmPassword = req.getParameter("confirmPassword");

        try {
            authService.registerBusinessOwner(
                    businessName, businessType, ownerName, email, mobile, password, confirmPassword, address
            );
            setFlashSuccess(req, "Business account created successfully! Please sign in with your registered email and password.");
            redirect(req, resp, "/login");
        } catch (ValidationException e) {
            preserveRegistrationForm(req, businessName, businessType, ownerName, email, mobile, address);
            req.setAttribute("errorMessage", e.getMessage());
            req.setAttribute("fieldErrors", e.getFieldErrors());
            forward(req, resp, "auth/register.jsp");
        } catch (DuplicateRecordException e) {
            preserveRegistrationForm(req, businessName, businessType, ownerName, email, mobile, address);
            req.setAttribute("errorMessage", e.getMessage());
            req.setAttribute("fieldErrors", Map.of(e.getField(), e.getMessage()));
            forward(req, resp, "auth/register.jsp");
        }
    }

    private void handleForgotPassword(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String email = ValidationUtil.trimToEmpty(req.getParameter("email"));
        try {
            String baseUrl = buildAppBaseUrl(req);
            passwordResetService.requestPasswordReset(email, baseUrl);
            req.setAttribute("successMessage",
                    "If an active account exists for that email address, a password reset link has been sent. "
                            + "Please check your inbox (link valid for " + PasswordResetService.TOKEN_TTL_MINUTES + " minutes).");
            forward(req, resp, "auth/forgot-password.jsp");
        } catch (ValidationException e) {
            req.setAttribute("email", email);
            req.setAttribute("errorMessage", e.getMessage());
            req.setAttribute("fieldErrors", e.getFieldErrors());
            forward(req, resp, "auth/forgot-password.jsp");
        }
    }

    private void handleResetPassword(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String token = ValidationUtil.trimToEmpty(req.getParameter("token"));
        String password = req.getParameter("password");
        String confirmPassword = req.getParameter("confirmPassword");

        try {
            passwordResetService.resetPassword(token, password, confirmPassword);
            setFlashSuccess(req, "Your password has been reset successfully. Please sign in with your new password.");
            redirect(req, resp, "/login");
        } catch (ValidationException e) {
            req.setAttribute("token", token);
            req.setAttribute("errorMessage", e.getMessage());
            req.setAttribute("fieldErrors", e.getFieldErrors());
            User user = passwordResetService.validateResetToken(token);
            req.setAttribute("tokenValid", user != null && !e.getFieldErrors().isEmpty());
            if (user != null) {
                req.setAttribute("resetEmail", user.getEmail());
            }
            forward(req, resp, "auth/reset-password.jsp");
        }
    }

    private String buildAppBaseUrl(HttpServletRequest req) {
        String scheme = req.getScheme();
        String host = req.getServerName();
        int port = req.getServerPort();
        boolean isDefaultPort = ("http".equalsIgnoreCase(scheme) && port == 80)
                || ("https".equalsIgnoreCase(scheme) && port == 443);
        return scheme + "://" + host + (isDefaultPort ? "" : ":" + port) + req.getContextPath();
    }

    private void handleLogout(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        redirect(req, resp, "/login?loggedOut=1");
    }

    private void preserveRegistrationForm(HttpServletRequest req, String businessName, String businessType,
                                          String ownerName, String email, String mobile, String address) {
        req.setAttribute("businessName", businessName);
        req.setAttribute("businessType", businessType);
        req.setAttribute("ownerName", ownerName);
        req.setAttribute("email", email);
        req.setAttribute("mobile", mobile);
        req.setAttribute("address", address);
    }
}
