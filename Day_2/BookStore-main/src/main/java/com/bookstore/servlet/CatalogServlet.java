package com.bookstore.servlet;

import com.bookstore.model.Book;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.Map;

/**
 * Displays the book catalogue stored in ServletContext.
 * Registered in web.xml with <init-param> currency=Rs. and <load-on-startup>1</load-on-startup>
 * (NO @WebServlet annotation to avoid duplicate registration).
 */
public class CatalogServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private String currency;

    @Override
    public void init() throws ServletException {
        // ServletConfig: read servlet-specific <init-param> from web.xml
        String configured = getServletConfig().getInitParameter("currency");
        this.currency = (configured != null && !configured.isBlank()) ? configured.trim() : "Rs.";

        // Lifecycle logging via ServletContext
        getServletContext().log("CatalogServlet.init() complete. Currency = " + this.currency);
    }

    @Override
    public void destroy() {
        getServletContext().log("CatalogServlet.destroy() called during shutdown.");
    }

    @Override
    @SuppressWarnings("unchecked")
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        ServletContext ctx = getServletContext();
        Map<Integer, Book> catalogue = (Map<Integer, Book>) ctx.getAttribute("catalogue");

        resp.setContentType("text/html; charset=UTF-8");
        PrintWriter out = resp.getWriter();
        out.println("<!DOCTYPE html><html><head><title>Catalog - BookStore</title></head>");
        out.println("<body style='margin:0;font-family:Arial,sans-serif;background:#f5f7fa;'>");

        // RequestDispatcher.include(): embed common header
        req.getRequestDispatcher("/header").include(req, resp);

        out.println("<div style='max-width:820px;margin:30px auto;background:#fff;padding:24px;border:1px solid #ddd;'>");
        out.println("  <h2>Book Catalogue</h2>");
        out.println("  <table border='1' cellpadding='10' cellspacing='0' style='width:100%;border-collapse:collapse;'>");
        out.println("    <tr style='background:#eef2f7;'><th>ID</th><th>Title</th><th>Author</th><th>Price</th><th>Action</th></tr>");

        String cartActionUrl = resp.encodeURL(req.getContextPath() + "/cart");
        if (catalogue != null) {
            for (Book book : catalogue.values()) {
                out.println("    <tr>");
                out.println("      <td>" + book.getId() + "</td>");
                out.println("      <td>" + HeaderServlet.escapeHtml(book.getTitle()) + "</td>");
                out.println("      <td>" + HeaderServlet.escapeHtml(book.getAuthor()) + "</td>");
                out.println("      <td>" + HeaderServlet.escapeHtml(currency) + " "
                        + String.format("%.2f", book.getPrice()) + "</td>");
                out.println("      <td>");
                // Cart changes use POST form + PRG redirect
                out.println("        <form method='post' action='" + cartActionUrl + "' style='margin:0;'>");
                out.println("          <input type='hidden' name='action' value='add'>");
                out.println("          <input type='hidden' name='bookId' value='" + book.getId() + "'>");
                out.println("          <button type='submit'>Add to Cart</button>");
                out.println("        </form>");
                out.println("      </td>");
                out.println("    </tr>");
            }
        }

        out.println("  </table>");
        out.println("</div></body></html>");
    }
}
