package com.tcet.servlets;

import java.io.IOException;
import java.io.PrintWriter;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet("/rewrite")
public class UrlRewriteServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {
        HttpSession session = req.getSession();
        Integer count = (Integer) session.getAttribute("count");
        count = (count == null) ? 1 : count + 1;
        session.setAttribute("count", count);

        String next = res.encodeURL(req.getContextPath() + "/rewrite");

        res.setContentType("text/html");
        PrintWriter out = res.getWriter();
        out.println("<h2>URL Rewriting Demo</h2>");
        out.println("<p>Click count: " + count + "</p>");
        out.println("<p>Session id: " + session.getId() + "</p>");
        out.println("<p>Session id from cookie? "
                + req.isRequestedSessionIdFromCookie() + "</p>");
        out.println("<p>Session id from URL? "
                + req.isRequestedSessionIdFromURL() + "</p>");
        out.println("<a href='" + next + "'>Click again</a>");
    }
}
