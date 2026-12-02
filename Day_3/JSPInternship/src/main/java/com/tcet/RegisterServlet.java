package com.tcet;

import java.io.IOException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/registerStudent")
public class RegisterServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");

        String name = request.getParameter("name");
        String roll = request.getParameter("roll");
        String department = request.getParameter("department");

        if (name == null || name.trim().isEmpty() ||
            roll == null || roll.trim().isEmpty() ||
            department == null || department.trim().isEmpty()) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "All fields are required.");
            return;
        }

        request.setAttribute("name", name.trim());
        request.setAttribute("roll", roll.trim());
        request.setAttribute("department", department.trim());

        request.getRequestDispatcher("/registerResult.jsp").forward(request, response);
    }
}
