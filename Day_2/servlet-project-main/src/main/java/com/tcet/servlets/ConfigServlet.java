package com.tcet.servlets;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.Enumeration;
import jakarta.servlet.ServletConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public class ConfigServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {
        ServletConfig cfg = getServletConfig();
        res.setContentType("text/html");
        PrintWriter out = res.getWriter();
        out.println("<h2>ServletConfig demo</h2>");
        out.println("<p>Servlet name: " + cfg.getServletName() + "</p>");
        out.println("<p>College: " + cfg.getInitParameter("college") + "</p>");
        out.println("<p>Department: " + cfg.getInitParameter("department") + "</p>");

        out.println("<h3>All init-params</h3><ul>");
        Enumeration<String> names = cfg.getInitParameterNames();
        while (names.hasMoreElements()) {
            String n = names.nextElement();
            out.println("<li>" + n + " = " + cfg.getInitParameter(n) + "</li>");
        }
        out.println("</ul>");
    }
}
