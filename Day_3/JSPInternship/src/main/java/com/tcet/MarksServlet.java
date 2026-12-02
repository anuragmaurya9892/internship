package com.tcet;

import java.io.IOException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/calculate")
public class MarksServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request,
                          HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");

        String name = request.getParameter("name");

        try {
            int m1 = Integer.parseInt(request.getParameter("m1"));
            int m2 = Integer.parseInt(request.getParameter("m2"));
            int m3 = Integer.parseInt(request.getParameter("m3"));

            if (m1 < 0 || m1 > 100 ||
                m2 < 0 || m2 > 100 ||
                m3 < 0 || m3 > 100) {
                response.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    "Marks must be between 0 and 100.");
                return;
            }

            int total = m1 + m2 + m3;
            double percentage = total / 3.0;
            String result = percentage >= 40 ? "PASS" : "FAIL";

            request.setAttribute("name", name);
            request.setAttribute("total", total);
            request.setAttribute("percentage", percentage);
            request.setAttribute("result", result);

            request.getRequestDispatcher("/resultMarks.jsp")
                   .forward(request, response);

        } catch (NumberFormatException ex) {
            response.sendError(
                HttpServletResponse.SC_BAD_REQUEST,
                "Please enter valid numeric marks.");
        }
    }
}
