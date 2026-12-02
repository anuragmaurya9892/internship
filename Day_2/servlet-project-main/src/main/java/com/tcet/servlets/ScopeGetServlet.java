package com.tcet.servlets;

import java.io.IOException;
import java.io.PrintWriter;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet("/scope-get")
public class ScopeGetServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        Object ses = (session == null) ? null : session.getAttribute("sesMsg");

        res.setContentType("text/html");
        PrintWriter out = res.getWriter();
        out.println("<h2>Attributes read</h2>");
        out.println("<p>request: " + req.getAttribute("reqMsg") + "</p>");
        out.println("<p>session: " + ses + "</p>");
        out.println("<p>application: " + getServletContext().getAttribute("appMsg") + "</p>");
    }
}
