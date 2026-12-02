package com.tcet.servlets;

import java.io.IOException;
import java.io.PrintWriter;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/scope-set")
public class ScopeSetServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {
        req.setAttribute("reqMsg", "I live for ONE request");
        req.getSession().setAttribute("sesMsg", "I live for ONE user session");
        getServletContext().setAttribute("appMsg", "I live until the app stops");

        res.setContentType("text/html");
        PrintWriter out = res.getWriter();
        out.println("<h2>Attributes stored</h2>");
        out.println("<p>request: " + req.getAttribute("reqMsg") + "</p>");
        out.println("<p>session: " + req.getSession().getAttribute("sesMsg") + "</p>");
        out.println("<p>application: " + getServletContext().getAttribute("appMsg") + "</p>");
        out.println("<a href='scope-get'>Go to scope-get</a>");
    }
}
