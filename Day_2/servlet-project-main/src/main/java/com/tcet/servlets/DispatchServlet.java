package com.tcet.servlets;

import java.io.IOException;
import java.io.PrintWriter;
import java.net.URLEncoder;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/dispatch")
public class DispatchServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {
        String user = req.getParameter("user");
        String mode = req.getParameter("mode");
        if (user == null) user = "Guest";
        if (mode == null) mode = "forward";

        req.setAttribute("user", user);
        res.setContentType("text/html");

        if (mode.equals("forward")) {
            RequestDispatcher rd = req.getRequestDispatcher("/welcome");
            rd.forward(req, res);
        } else if (mode.equals("include")) {
            PrintWriter out = res.getWriter();
            out.println("<html><body>");
            req.getRequestDispatcher("/header").include(req, res);
            out.println("<p>Main content written by DispatchServlet for " + user + "</p>");
            out.println("</body></html>");
        } else if (mode.equals("redirect")) {
            res.sendRedirect(req.getContextPath() + "/welcome?user="
                    + URLEncoder.encode(user, "UTF-8"));
        }
    }
}
