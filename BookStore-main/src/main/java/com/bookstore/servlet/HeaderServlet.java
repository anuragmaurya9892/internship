package com.bookstore.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.Map;

/**
 * Renders the common navigation header included on every page via RequestDispatcher.include().
 * Also provides the shared escapeHtml() XSS-prevention helper.
 * Registered in web.xml (no @WebServlet annotation).
 */
public class HeaderServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    /**
     * Escapes HTML special characters to prevent Cross-Site Scripting (XSS).
     */
    public static String escapeHtml(String input) {
        if (input == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(input.length());
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            switch (c) {
                case '&' -> sb.append("&amp;");
                case '<' -> sb.append("&lt;");
                case '>' -> sb.append("&gt;");
                case '"' -> sb.append("&quot;");
                case '\'' -> sb.append("&#39;");
                default -> sb.append(c);
            }
        }
        return sb.toString();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        renderHeader(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        // Supports include() even if triggered from a POST request
        renderHeader(req, resp);
    }

    @SuppressWarnings("unchecked")
    private void renderHeader(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        // ServletContext: read <context-param> storeName from web.xml
        String storeName = getServletContext().getInitParameter("storeName");
        if (storeName == null || storeName.isBlank()) {
            storeName = "Online Book Store";
        }

        // getSession(false): do not create a session just to render the header
        HttpSession session = req.getSession(false);
        String user = (session != null) ? (String) session.getAttribute("user") : null;

        int cartCount = 0;
        if (session != null) {
            Map<Integer, Integer> cart = (Map<Integer, Integer>) session.getAttribute("cart");
            if (cart != null) {
                for (int qty : cart.values()) {
                    cartCount += qty;
                }
            }
        }

        String ctx = req.getContextPath();
        PrintWriter out = resp.getWriter();

        out.println("<div style='background:#1f3a5f;color:#ffffff;padding:12px 20px;"
                + "font-family:Arial,sans-serif;display:flex;justify-content:space-between;align-items:center;'>");
        out.println("  <div><strong>" + escapeHtml(storeName) + "</strong></div>");
        out.println("  <div>");

        if (user != null) {
            out.println("    <span style='margin-right:16px;'>User: <strong>" + escapeHtml(user) + "</strong></span>");
            // URL rewriting: encodeURL() on every navigation link for cookie-less browsers
            out.println("    <a style='color:#fff;margin-right:12px;' href='" + resp.encodeURL(ctx + "/home") + "'>Home</a>");
            out.println("    <a style='color:#fff;margin-right:12px;' href='" + resp.encodeURL(ctx + "/catalog") + "'>Catalog</a>");
            out.println("    <a style='color:#fff;margin-right:12px;' href='" + resp.encodeURL(ctx + "/cart") + "'>Cart (" + cartCount + ")</a>");
            out.println("    <a style='color:#fff;margin-right:12px;' href='" + resp.encodeURL(ctx + "/checkout") + "'>Checkout</a>");
            out.println("    <a style='color:#ffd166;' href='" + resp.encodeURL(ctx + "/logout") + "'>Logout</a>");
        } else {
            out.println("    <a style='color:#fff;margin-right:12px;' href='" + resp.encodeURL(ctx + "/index.html") + "'>Welcome</a>");
            out.println("    <a style='color:#ffd166;' href='" + resp.encodeURL(ctx + "/login") + "'>Login</a>");
        }

        out.println("  </div>");
        out.println("</div>");
    }
}
