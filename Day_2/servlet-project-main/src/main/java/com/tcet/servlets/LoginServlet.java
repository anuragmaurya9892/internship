package com.tcet.servlets;

import java.io.IOException;
import java.io.PrintWriter;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet("/login")
public class LoginServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {
        String user = req.getParameter("username");
        String pass = req.getParameter("password");

        if ("student".equals(user) && "java123".equals(pass)) {
            HttpSession old = req.getSession(false);
            if (old != null) old.invalidate();
            HttpSession session = req.getSession(true);
            session.setAttribute("user", user);
            session.setMaxInactiveInterval(5 * 60);
            res.sendRedirect(req.getContextPath() + "/dashboard");
        } else {
            res.setContentType("text/html");
            PrintWriter out = res.getWriter();
            out.println("<p style='color:red'>Invalid username or password.</p>");
            out.println("<a href='login.html'>Try again</a>");
        }
    }
}
