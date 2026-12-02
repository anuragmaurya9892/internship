package com.bookstore.servlet;

import com.bookstore.model.Book;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Handles checkout review/empty-cart view (GET) and order placement (POST with PRG).
 */
@WebServlet("/checkout")
public class CheckoutServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    @SuppressWarnings("unchecked")
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        Map<Integer, Integer> cart = (session != null)
                ? (Map<Integer, Integer>) session.getAttribute("cart")
                : null;
        Map<Integer, Integer> lastOrder = (session != null)
                ? (Map<Integer, Integer>) session.getAttribute("lastOrder")
                : null;
        Map<Integer, Book> catalogue = (Map<Integer, Book>) getServletContext().getAttribute("catalogue");

        resp.setContentType("text/html; charset=UTF-8");
        PrintWriter out = resp.getWriter();
        out.println("<!DOCTYPE html><html><head><title>Checkout - BookStore</title></head>");
        out.println("<body style='margin:0;font-family:Arial,sans-serif;background:#f5f7fa;'>");

        // RequestDispatcher.include(): embed common header
        req.getRequestDispatcher("/header").include(req, resp);

        out.println("<div style='max-width:820px;margin:30px auto;background:#fff;padding:24px;border:1px solid #ddd;'>");

        String status = req.getParameter("status");
        if ("success".equals(status) && lastOrder != null && !lastOrder.isEmpty()) {
            out.println("  <h2>Order Confirmed</h2>");
            out.println("  <p style='color:#155724;background:#d4edda;padding:10px;border:1px solid #c3e6cb;'>"
                    + "Thank you! Your order has been placed and your cart has been emptied.</p>");
            renderOrderTable(out, lastOrder, catalogue);
            out.println("  <p style='margin-top:16px;'><a href='"
                    + resp.encodeURL(req.getContextPath() + "/catalog") + "'>Back to Catalogue</a></p>");
        } else if (cart == null || cart.isEmpty()) {
            // Friendly message when checking out an empty cart (never an error)
            out.println("  <h2>Checkout</h2>");
            out.println("  <p>Your cart is empty, so there is nothing to check out yet.</p>");
            out.println("  <p><a href='" + resp.encodeURL(req.getContextPath() + "/catalog")
                    + "'>Browse Catalogue</a></p>");
        } else {
            out.println("  <h2>Review &amp; Confirm Order</h2>");
            renderOrderTable(out, cart, catalogue);
            String checkoutUrl = resp.encodeURL(req.getContextPath() + "/checkout");
            out.println("  <form method='post' action='" + checkoutUrl + "' style='margin-top:16px;'>");
            out.println("    <button type='submit' style='padding:8px 18px;'>Confirm Order</button>");
            out.println("  </form>");
        }

        out.println("</div></body></html>");
    }

    @Override
    @SuppressWarnings("unchecked")
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");

        HttpSession session = req.getSession(false);
        if (session == null) {
            resp.sendRedirect(resp.encodeRedirectURL(req.getContextPath() + "/login.html"));
            return;
        }

        Map<Integer, Integer> cart = (Map<Integer, Integer>) session.getAttribute("cart");
        if (cart == null || cart.isEmpty()) {
            // Empty cart redirects cleanly to GET /checkout to show friendly message
            resp.sendRedirect(resp.encodeRedirectURL(req.getContextPath() + "/checkout"));
            return;
        }

        synchronized (session) {
            // Save order snapshot for the confirmation summary, then empty the cart
            session.setAttribute("lastOrder", new LinkedHashMap<>(cart));
            cart.clear();
        }

        // PRG pattern: keep user logged in and redirect to order summary
        resp.sendRedirect(resp.encodeRedirectURL(req.getContextPath() + "/checkout?status=success"));
    }

    private void renderOrderTable(PrintWriter out, Map<Integer, Integer> items, Map<Integer, Book> catalogue) {
        out.println("  <table border='1' cellpadding='10' cellspacing='0' style='width:100%;border-collapse:collapse;'>");
        out.println("    <tr style='background:#eef2f7;'><th>Title</th><th>Price</th><th>Qty</th><th>Line Total</th></tr>");
        double grandTotal = 0.0;
        for (Map.Entry<Integer, Integer> entry : items.entrySet()) {
            Book book = (catalogue != null) ? catalogue.get(entry.getKey()) : null;
            if (book == null) {
                continue;
            }
            int qty = entry.getValue();
            double lineTotal = book.getPrice() * qty;
            grandTotal += lineTotal;
            out.println("    <tr>");
            out.println("      <td>" + HeaderServlet.escapeHtml(book.getTitle()) + "</td>");
            out.println("      <td>Rs. " + String.format("%.2f", book.getPrice()) + "</td>");
            out.println("      <td>" + qty + "</td>");
            out.println("      <td>Rs. " + String.format("%.2f", lineTotal) + "</td>");
            out.println("    </tr>");
        }
        out.println("    <tr style='background:#f9fafb;'>");
        out.println("      <td colspan='3' align='right'><strong>Grand Total:</strong></td>");
        out.println("      <td><strong>Rs. " + String.format("%.2f", grandTotal) + "</strong></td>");
        out.println("    </tr>");
        out.println("  </table>");
    }
}
