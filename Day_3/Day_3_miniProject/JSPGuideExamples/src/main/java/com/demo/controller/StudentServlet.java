package com.demo.controller;

import com.demo.Student;
import com.demo.StudentDao;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/** Controller from Section 9 (MVC integration example). */
@WebServlet("/students")
public class StudentServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setAttribute("students", StudentDao.findAll());              // data for the view
        req.getRequestDispatcher("/WEB-INF/views/list.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        Student s = new Student();
        s.setName(req.getParameter("name"));
        try {
            s.setMarks(Integer.parseInt(req.getParameter("marks")));
        } catch (NumberFormatException e) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "Marks must be a number");
            return;
        }
        StudentDao.add(s);
        resp.sendRedirect(req.getContextPath() + "/students");           // Post/Redirect/Get
    }
}
