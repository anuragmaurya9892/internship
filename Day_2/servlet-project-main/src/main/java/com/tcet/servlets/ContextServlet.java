package com.tcet.servlets;

import java.io.IOException;
import java.io.PrintWriter;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/context")
public class ContextServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {
        ServletContext ctx = getServletContext();
        Integer visits;
        synchronized (ctx) {
            visits = (Integer) ctx.getAttribute("visits");
            visits = (visits == null) ? 1 : visits + 1;
            ctx.setAttribute("visits", visits);
        }

        res.setContentType("text/html");
        PrintWriter out = res.getWriter();
        out.println("<h2>" + ctx.getInitParameter("appName") + "</h2>");
        out.println("<p>Support: " + ctx.getInitParameter("supportEmail") + "</p>");
        out.println("<p>Total visits by all users: " + visits + "</p>");
        out.println("<hr>");
        out.println("<p>Context path: " + ctx.getContextPath() + "</p>");
        out.println("<p>Server: " + ctx.getServerInfo() + "</p>");
        out.println("<p>Servlet API: " + ctx.getMajorVersion() + "."
                + ctx.getMinorVersion() + "</p>");
        out.println("<p>Real path of /: " + ctx.getRealPath("/") + "</p>");
    }
}
