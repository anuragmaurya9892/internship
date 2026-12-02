package com.tcet.servlets;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.Date;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet("/dashboard")
public class DashboardServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("user") == null) {
            res.sendRedirect(req.getContextPath() + "/login.html");
            return;
        }

        Integer views = (Integer) session.getAttribute("views");
        views = (views == null) ? 1 : views + 1;
        session.setAttribute("views", views);

        res.setContentType("text/html");
        res.setHeader("Cache-Control", "no-store");
        PrintWriter out = res.getWriter();
        out.println("<h2>Welcome, " + session.getAttribute("user") + "</h2>");
        out.println("<p>Dashboard views in this session: " + views + "</p>");
        out.println("<p>Session id: " + session.getId() + "</p>");
        out.println("<p>Created: " + new Date(session.getCreationTime()) + "</p>");
        out.println("<p>Last accessed: " + new Date(session.getLastAccessedTime()) + "</p>");
        out.println("<p>Timeout (seconds): " + session.getMaxInactiveInterval() + "</p>");
        out.println("<p>Active sessions: " + getServletContext().getAttribute("activeSessions") + "</p>");
        out.println("<a href='logout'>Logout</a>");
    }
}
