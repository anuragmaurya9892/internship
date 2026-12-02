package com.tcet.servlets;

import java.io.IOException;
import java.io.PrintWriter;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/welcome")
public class WelcomeServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {
        String user = (String) req.getAttribute("user");
        if (user == null) user = req.getParameter("user");

        res.setContentType("text/html");
        PrintWriter out = res.getWriter();
        out.println("<h2>Welcome page</h2>");
        out.println("<p>Welcome, " + user + "!</p>");
        out.println("<p>URL seen by the servlet: " + req.getRequestURI() + "</p>");
    }
}
