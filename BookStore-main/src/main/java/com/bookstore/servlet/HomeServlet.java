package com.bookstore.servlet;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Authenticated home page showing active user count and thread-safe visit count.
 */
@WebServlet("/home")
public class HomeServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        String user = (session != null) ? (String) session.getAttribute("user") : "Guest";

        ServletContext ctx = getServletContext();
        String storeName = ctx.getInitParameter("storeName");

        // Application-scope AtomicInteger counters initialized by AppListener
        AtomicInteger activeUsers = (AtomicInteger) ctx.getAttribute("activeUsers");
        AtomicInteger visitCount = (AtomicInteger) ctx.getAttribute("visitCount");

        int active = (activeUsers != null) ? activeUsers.get() : 0;
        int visits = (visitCount != null) ? visitCount.incrementAndGet() : 0;

        resp.setContentType("text/html; charset=UTF-8");
        PrintWriter out = resp.getWriter();
        out.println("<!DOCTYPE html><html><head><title>Home - BookStore</title></head>");
        out.println("<body style='margin:0;font-family:Arial,sans-serif;background:#f5f7fa;'>");

        // RequestDispatcher.include(): embed common header
        req.getRequestDispatcher("/header").include(req, resp);

        out.println("<div style='max-width:720px;margin:30px auto;background:#fff;padding:24px;border:1px solid #ddd;'>");
        out.println("  <h2>Welcome, " + HeaderServlet.escapeHtml(user) + "!</h2>");
        out.println("  <p>You are signed in to <strong>" + HeaderServlet.escapeHtml(storeName) + "</strong>.</p>");

        out.println("  <table border='1' cellpadding='10' cellspacing='0' style='border-collapse:collapse;margin:16px 0;'>");
        out.println("    <tr><th>Metric</th><th>Value</th></tr>");
        out.println("    <tr><td>Active Users (Live Sessions)</td><td><strong>" + active + "</strong></td></tr>");
        out.println("    <tr><td>Total Home Page Visits</td><td><strong>" + visits + "</strong></td></tr>");
        out.println("  </table>");

        String catalogUrl = resp.encodeURL(req.getContextPath() + "/catalog");
        String cartUrl = resp.encodeURL(req.getContextPath() + "/cart");
        out.println("  <p><a href='" + catalogUrl + "'>Browse Book Catalog</a> | "
                + "<a href='" + cartUrl + "'>View Shopping Cart</a></p>");
        out.println("</div></body></html>");
    }
}
