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
 * Manages viewing the shopping cart (GET) and adding/removing items (POST with PRG).
 */
@WebServlet("/cart")
public class CartServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    @SuppressWarnings("unchecked")
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        Map<Integer, Integer> cart = (session != null)
                ? (Map<Integer, Integer>) session.getAttribute("cart")
                : null;
        Map<Integer, Book> catalogue = (Map<Integer, Book>) getServletContext().getAttribute("catalogue");

        resp.setContentType("text/html; charset=UTF-8");
        PrintWriter out = resp.getWriter();
        out.println("<!DOCTYPE html><html><head><title>Shopping Cart - BookStore</title></head>");
        out.println("<body style='margin:0;font-family:Arial,sans-serif;background:#f5f7fa;'>");

        // RequestDispatcher.include(): embed common header
        req.getRequestDispatcher("/header").include(req, resp);

        out.println("<div style='max-width:860px;margin:30px auto;background:#fff;padding:24px;border:1px solid #ddd;'>");
        out.println("  <h2>Your Shopping Cart</h2>");

        if (cart == null || cart.isEmpty()) {
            out.println("  <p>Your shopping cart is currently empty.</p>");
            out.println("  <p><a href='" + resp.encodeURL(req.getContextPath() + "/catalog")
                    + "'>Browse Catalogue</a></p>");
        } else {
            out.println("  <table border='1' cellpadding='10' cellspacing='0' style='width:100%;border-collapse:collapse;'>");
            out.println("    <tr style='background:#eef2f7;'>"
                    + "<th>Title</th><th>Unit Price</th><th>Quantity</th><th>Line Total</th><th>Action</th></tr>");

            double grandTotal = 0.0;
            String cartActionUrl = resp.encodeURL(req.getContextPath() + "/cart");

            for (Map.Entry<Integer, Integer> entry : cart.entrySet()) {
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
                out.println("      <td>");
                out.println("        <form method='post' action='" + cartActionUrl + "' style='margin:0;'>");
                out.println("          <input type='hidden' name='action' value='remove'>");
                out.println("          <input type='hidden' name='bookId' value='" + book.getId() + "'>");
                out.println("          <button type='submit'>Remove</button>");
                out.println("        </form>");
                out.println("      </td>");
                out.println("    </tr>");
            }

            out.println("    <tr style='background:#f9fafb;'>");
            out.println("      <td colspan='3' align='right'><strong>Grand Total:</strong></td>");
            out.println("      <td colspan='2'><strong>Rs. " + String.format("%.2f", grandTotal) + "</strong></td>");
            out.println("    </tr>");
            out.println("  </table>");

            String checkoutUrl = resp.encodeURL(req.getContextPath() + "/checkout");
            String catalogUrl = resp.encodeURL(req.getContextPath() + "/catalog");
            out.println("  <div style='margin-top:16px;display:flex;gap:12px;align-items:center;'>");
            out.println("    <form method='post' action='" + checkoutUrl + "' style='margin:0;'>");
            out.println("      <button type='submit' style='padding:8px 18px;'>Checkout</button>");
            out.println("    </form>");
            out.println("    <a href='" + catalogUrl + "'>Continue Shopping</a>");
            out.println("  </div>");
        }

        out.println("</div></body></html>");
    }

    @Override
    @SuppressWarnings("unchecked")
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");

        String action = req.getParameter("action");
        String bookIdParam = req.getParameter("bookId");

        // Input validation: action and bookId must be present
        if (action == null || (!"add".equals(action) && !"remove".equals(action))) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid cart action.");
            return;
        }
        if (bookIdParam == null || bookIdParam.isBlank()) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "Missing bookId parameter.");
            return;
        }

        int bookId;
        try {
            bookId = Integer.parseInt(bookIdParam.trim());
        } catch (NumberFormatException e) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid bookId: must be a number.");
            return;
        }

        Map<Integer, Book> catalogue = (Map<Integer, Book>) getServletContext().getAttribute("catalogue");
        if (catalogue == null || !catalogue.containsKey(bookId)) {
            // Unknown book ID -> HTTP 404 (triggers web.xml <error-page> for 404)
            resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Book not found with ID: " + bookId);
            return;
        }

        HttpSession session = req.getSession(false);
        if (session == null) {
            resp.sendRedirect(resp.encodeRedirectURL(req.getContextPath() + "/login.html"));
            return;
        }

        synchronized (session) {
            Map<Integer, Integer> cart = (Map<Integer, Integer>) session.getAttribute("cart");
            if (cart == null) {
                cart = new LinkedHashMap<>();
                session.setAttribute("cart", cart);
            }
            if ("add".equals(action)) {
                cart.merge(bookId, 1, Integer::sum);
            } else {
                cart.remove(bookId);
            }
        }

        // PRG pattern: redirect to GET /cart to prevent duplicate POST on refresh
        resp.sendRedirect(resp.encodeRedirectURL(req.getContextPath() + "/cart"));
    }
}
