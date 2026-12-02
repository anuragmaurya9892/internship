package com.tcet.servlets;

import java.io.IOException;
import java.io.PrintWriter;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/greet")
public class GreetServlet extends HttpServlet {

    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;").replace("\"", "&quot;");
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {
        res.setContentType("text/html");
        PrintWriter out = res.getWriter();
        out.println("<h2>GET request received</h2>");
        out.println("<p>Hello, " + esc(req.getParameter("name")) + "</p>");
        out.println("<p>Method: " + req.getMethod() + "</p>");
        out.println("<p>Query string: " + esc(req.getQueryString()) + "</p>");
        out.println("<p>Request URI: " + req.getRequestURI() + "</p>");
        out.println("<p>Browser: " + esc(req.getHeader("User-Agent")) + "</p>");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        res.setContentType("text/html");
        PrintWriter out = res.getWriter();
        out.println("<h2>POST request received</h2>");
        out.println("<p>Hello, " + esc(req.getParameter("name")) + "</p>");
        out.println("<p>Course: " + esc(req.getParameter("course")) + "</p>");
        out.println("<p>Method: " + req.getMethod() + "</p>");
        out.println("<p>Query string: " + req.getQueryString() + "</p>");
        out.println("<p>Content type: " + req.getContentType() + "</p>");
    }
}
