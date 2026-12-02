package com.bookstore.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.LinkedHashMap;

/**
 * Handles GET (render login form with cookie pre-fill + request error)
 * and POST (authenticate hard-coded student/java123 user).
 */
@WebServlet("/login")
public class LoginServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final String VALID_USER = "student";
    private static final String VALID_PASS = "java123";
    private static final int SEVEN_DAYS_SECONDS = 7 * 24 * 60 * 60;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        // Request-scope attribute: error message forwarded after failed login
        String error = (String) req.getAttribute("error");

        // If already logged in and not displaying a login error, go to /home
        HttpSession existing = req.getSession(false);
        if (error == null && existing != null && existing.getAttribute("user") != null) {
            resp.sendRedirect(resp.encodeRedirectURL(req.getContextPath() + "/home"));
            return;
        }

        // Cookie: read "savedUser" cookie to pre-fill username (never store password)
        String savedUser = "";
        Cookie[] cookies = req.getCookies();
        if (cookies != null) {
            for (Cookie c : cookies) {
                if ("savedUser".equals(c.getName()) && c.getValue() != null) {
                    savedUser = c.getValue();
                    break;
                }
            }
        }

        resp.setContentType("text/html; charset=UTF-8");
        PrintWriter out = resp.getWriter();
        out.println("<!DOCTYPE html><html><head><title>Login - BookStore</title></head>");
        out.println("<body style='margin:0;font-family:Arial,sans-serif;background:#f5f7fa;'>");

        // RequestDispatcher.include(): embed common header
        req.getRequestDispatcher("/header").include(req, resp);

        out.println("<div style='max-width:420px;margin:40px auto;background:#fff;padding:24px;border:1px solid #ddd;'>");
        out.println("  <h2>Student Login</h2>");

        if (error != null && !error.isBlank()) {
            out.println("  <p style='color:#b00020;background:#fdecea;padding:10px;border:1px solid #f5c2c7;'>"
                    + HeaderServlet.escapeHtml(error) + "</p>");
        }

        // URL rewriting on form action
        String actionUrl = resp.encodeURL(req.getContextPath() + "/login");
        out.println("  <form method='post' action='" + actionUrl + "'>");
        out.println("    <p><label>Username:<br>");
        out.println("      <input type='text' name='username' value='"
                + HeaderServlet.escapeHtml(savedUser) + "' required style='width:100%;padding:6px;'></label></p>");
        out.println("    <p><label>Password:<br>");
        out.println("      <input type='password' name='password' required style='width:100%;padding:6px;'></label></p>");
        String checkedAttr = savedUser.isEmpty() ? "" : " checked";
        out.println("    <p><label><input type='checkbox' name='remember' value='yes'" + checkedAttr
                + "> Remember my username</label></p>");
        out.println("    <p><button type='submit' style='padding:8px 18px;'>Login</button></p>");
        out.println("  </form>");
        out.println("  <p style='color:#555;font-size:13px;'>Demo account: <code>student</code> / <code>java123</code></p>");
        out.println("</div></body></html>");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        // When RequestDispatcher.forward("/login") arrives from a failed POST, render the GET form
        if (req.getAttribute("error") != null) {
            doGet(req, resp);
            return;
        }

        // Character encoding before reading POST parameters
        req.setCharacterEncoding("UTF-8");

        String username = req.getParameter("username");
        String password = req.getParameter("password");
        String remember = req.getParameter("remember");

        // Input validation: reject null/blank fields
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            req.setAttribute("error", "Username and password are required.");
            // RequestDispatcher.forward(): internal forward back to /login with error
            req.getRequestDispatcher("/login").forward(req, resp);
            return;
        }

        String trimmedUser = username.trim();
        if (!VALID_USER.equals(trimmedUser) || !VALID_PASS.equals(password)) {
            req.setAttribute("error", "Invalid username or password.");
            // RequestDispatcher.forward(): forward back to /login keeping request attribute
            req.getRequestDispatcher("/login").forward(req, resp);
            return;
        }

        // Create session and protect against session fixation
        HttpSession session = req.getSession(true);
        req.changeSessionId();
        session.setMaxInactiveInterval(30 * 60);

        // Session-scope attributes: user and cart (LinkedHashMap preserves insertion order)
        session.setAttribute("user", trimmedUser);
        if (session.getAttribute("cart") == null) {
            session.setAttribute("cart", new LinkedHashMap<Integer, Integer>());
        }

        // Cookie handling: store username only (never password) for 7 days
        Cookie userCookie = new Cookie("savedUser", trimmedUser);
        userCookie.setHttpOnly(true);
        userCookie.setPath("/");
        if (remember != null) {
            userCookie.setMaxAge(SEVEN_DAYS_SECONDS);
        } else {
            userCookie.setMaxAge(0); // Delete existing cookie if unchecked
        }
        resp.addCookie(userCookie);

        // PRG pattern: sendRedirect after successful POST login
        resp.sendRedirect(resp.encodeRedirectURL(req.getContextPath() + "/home"));
    }
}
