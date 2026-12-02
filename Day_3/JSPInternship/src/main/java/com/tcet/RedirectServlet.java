package com.tcet;

import java.io.IOException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Demonstrates forward versus redirect (Section 10.3). */
@WebServlet("/redirectDemo")
public class RedirectServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response)
            throws ServletException, IOException {

        if ("forward".equals(request.getParameter("type"))) {
            // Forward to a JSP using the same request
            request.getRequestDispatcher("/marks.jsp")
                   .forward(request, response);
        } else {
            // Redirect the browser to another URL
            response.sendRedirect("marks.jsp");
        }
    }
}
